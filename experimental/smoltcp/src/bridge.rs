//! Experimental one-connection IP device; not packaged in the Android application.
use std::{cell::RefCell, collections::VecDeque, panic::{catch_unwind, AssertUnwindSafe}};
use smoltcp::{iface::{Config,Interface,SocketSet,SocketHandle},phy::{Device,DeviceCapabilities,Medium,RxToken,TxToken},socket::tcp,time::Instant,wire::{HardwareAddress,IpAddress,IpCidr}};
use jni::{JNIEnv,objects::{JClass,JByteArray},sys::{jint,jlong,jbyteArray}};
const MTU:usize=1500;
const QUEUE:usize=16;
#[derive(Default)]
struct Wire { rx:VecDeque<Vec<u8>>, tx:VecDeque<Vec<u8>> }
struct Rx(Vec<u8>);
struct Tx<'a>(&'a mut VecDeque<Vec<u8>>);
impl RxToken for Rx {fn consume<R,F>(self,f:F)->R where F:FnOnce(&[u8])->R {f(&self.0)}}
impl TxToken for Tx<'_> {fn consume<R,F>(self,len:usize,f:F)->R where F:FnOnce(&mut[u8])->R {let mut data=vec![0;len];let result=f(&mut data);if len<=MTU&&self.0.len()<QUEUE {self.0.push_back(data);}result}}
impl Device for Wire {
    type RxToken<'a> = Rx where Self:'a;
    type TxToken<'a> = Tx<'a> where Self:'a;
    fn receive(&mut self,_:Instant)->Option<(Rx,Tx<'_>)>{if self.tx.len()>=QUEUE{return None;}Some((Rx(self.rx.pop_front()?),Tx(&mut self.tx)))}
    fn transmit(&mut self,_:Instant)->Option<Tx<'_>>{if self.tx.len()>=QUEUE{None}else{Some(Tx(&mut self.tx))}}
    fn capabilities(&self)->DeviceCapabilities{let mut c=DeviceCapabilities::default();c.medium=Medium::Ip;c.max_transmission_unit=MTU;c.max_burst_size=Some(QUEUE);c}
}
struct Engine {wire:Wire,iface:Interface,sockets:SocketSet<'static>,handle:SocketHandle,now:i64}
impl Engine {
    fn new(family:i32,seed:u64)->Result<Self,()> {
        let (ip,prefix)=match family{4=>(IpAddress::v4(10,231,0,2),24),6=>(IpAddress::v6(0xfd42,0x4250,0,0,0,0,0,2),64),_=>return Err(())};
        let mut wire=Wire::default();let mut cfg=Config::new(HardwareAddress::Ip);cfg.random_seed=seed;
        let mut iface=Interface::new(cfg,&mut wire,Instant::from_millis(0));iface.update_ip_addrs(|a|{a.push(IpCidr::new(ip,prefix)).expect("single address");});
        let mut sockets=SocketSet::new(vec![]);let mut socket=tcp::Socket::new(tcp::SocketBuffer::new(vec![0;4096]),tcp::SocketBuffer::new(vec![0;4096]));
        socket.listen((ip,53)).map_err(|_|())?;let handle=sockets.add(socket);Ok(Self{wire,iface,sockets,handle,now:0})
    }
    fn offer(&mut self,data:Vec<u8>)->bool{if data.is_empty()||data.len()>MTU||self.wire.rx.len()>=QUEUE{return false;}self.wire.rx.push_back(data);true}
    fn poll(&mut self,now:i64)->Result<(),()>{if now<self.now||now>i64::MAX/1000{return Err(());}self.now=now;self.iface.poll(Instant::from_millis(now),&mut self.wire,&mut self.sockets);Ok(())}
    fn read(&mut self)->Result<Vec<u8>,()>{let s=self.sockets.get_mut::<tcp::Socket>(self.handle);if !s.can_recv(){return Ok(vec![]);}let mut data=vec![0;4096];let n=s.recv_slice(&mut data).map_err(|_|())?;data.truncate(n);Ok(data)}
    fn state(&self)->i32 {match self.sockets.get::<tcp::Socket>(self.handle).state(){tcp::State::Listen|tcp::State::SynReceived=>0,tcp::State::Established=>1,tcp::State::CloseWait=>2,_=>3}}
    fn abort(&mut self){self.sockets.get_mut::<tcp::Socket>(self.handle).abort();}
    fn write(&mut self,data:&[u8])->Result<usize,()>{let s=self.sockets.get_mut::<tcp::Socket>(self.handle);if !s.can_send(){return Ok(0);}s.send_slice(data).map_err(|_|())}
}
// Thread-local ownership avoids sharing native pointers across JNI calls.
thread_local!{static ENGINE:RefCell<Option<Engine>>=const{RefCell::new(None)};}
fn run<T>(f:impl FnOnce()->Result<T,()>)->Result<T,()>{catch_unwind(AssertUnwindSafe(f)).map_err(|_|())?}
fn with_engine<T>(f:impl FnOnce(&mut Engine)->Result<T,()>)->Result<T,()>{ENGINE.with(|slot|f(slot.borrow_mut().as_mut().ok_or(())?))}
fn input(env:&JNIEnv<'_>,data:&JByteArray<'_>,max:usize)->Result<Vec<u8>,()>{let len=env.get_array_length(data).map_err(|_|())?;if len<=0||len as usize>max{return Err(());}env.convert_byte_array(data).map_err(|_|())}
fn output(env:&JNIEnv<'_>,result:Result<Vec<u8>,()>)->jbyteArray{match result{Ok(data)=>env.byte_array_from_slice(&data).map(|a|a.into_raw()).unwrap_or(std::ptr::null_mut()),Err(())=>std::ptr::null_mut()}}
#[no_mangle] pub extern "system" fn Java_fr_bloquepub_experimental_NativeTcp_start(_env:JNIEnv,_class:JClass,family:jint,seed:jlong)->jint{run(||ENGINE.with(|slot|{let mut s=slot.borrow_mut();if s.is_some(){return Err(());}*s=Some(Engine::new(family,seed as u64)?);Ok(0)})).unwrap_or(-1)}
#[no_mangle] pub extern "system" fn Java_fr_bloquepub_experimental_NativeTcp_stop(_env:JNIEnv,_class:JClass)->jint{run(||ENGINE.with(|slot|{slot.borrow_mut().take();Ok(0)})).unwrap_or(-1)}
#[no_mangle] pub extern "system" fn Java_fr_bloquepub_experimental_NativeTcp_offer(env:JNIEnv,_class:JClass,data:JByteArray)->jint{run(||{let d=input(&env,&data,MTU)?;with_engine(|e|Ok(if e.offer(d){1}else{0}))}).unwrap_or(-1)}
#[no_mangle] pub extern "system" fn Java_fr_bloquepub_experimental_NativeTcp_poll(_env:JNIEnv,_class:JClass,now:jlong)->jint{run(||with_engine(|e|{e.poll(now)?;Ok(0)})).unwrap_or(-1)}
#[no_mangle] pub extern "system" fn Java_fr_bloquepub_experimental_NativeTcp_take(env:JNIEnv,_class:JClass)->jbyteArray{output(&env,run(||with_engine(|e|Ok(e.wire.tx.pop_front().unwrap_or_default()))))}
#[no_mangle] pub extern "system" fn Java_fr_bloquepub_experimental_NativeTcp_read(env:JNIEnv,_class:JClass)->jbyteArray{output(&env,run(||with_engine(Engine::read)))}
#[no_mangle] pub extern "system" fn Java_fr_bloquepub_experimental_NativeTcp_write(env:JNIEnv,_class:JClass,data:JByteArray)->jint{run(||{let d=input(&env,&data,4096)?;with_engine(|e|Ok(e.write(&d)? as jint))}).unwrap_or(-1)}
#[no_mangle] pub extern "system" fn Java_fr_bloquepub_experimental_NativeTcp_selfTest(_env:JNIEnv,_class:JClass,family:jint)->jint{run(||{let ip=match family{4=>IpAddress::v4(10,231,0,2),6=>IpAddress::v6(0xfd42,0x4250,0,0,0,0,0,2),_=>return Err(())};super::exercise(ip).map_err(|_|())?;Ok(0)}).unwrap_or(-1)}
#[cfg(test)] mod tests {use super::*;#[test]fn queue_and_time(){let mut e=Engine::new(4,123).unwrap();for _ in 0..QUEUE{assert!(e.offer(vec![0;20]));}assert!(!e.offer(vec![0;20]));assert!(!e.offer(vec![0;1501]));e.poll(10).unwrap();assert!(e.poll(9).is_err());assert!(Engine::new(5,1).is_err());}}

#[no_mangle] pub extern "system" fn Java_fr_bloquepub_experimental_NativeTcp_state(_env:JNIEnv,_class:JClass)->jint{run(||with_engine(|e|Ok(e.state()))).unwrap_or(-1)}
#[no_mangle] pub extern "system" fn Java_fr_bloquepub_experimental_NativeTcp_abort(_env:JNIEnv,_class:JClass)->jint{run(||with_engine(|e|{e.abort();Ok(0)})).unwrap_or(-1)}

#[cfg(test)] mod lifecycle_tests {
    use super::*;
    #[test] fn abort_is_terminal_for_one_shot_engine() {
        for family in [4,6] {
            let mut e=Engine::new(family,456).unwrap();
            assert_eq!(e.state(),0);
            e.abort();
            assert_eq!(e.state(),3);
            e.poll(1).unwrap();
            assert_eq!(e.state(),3);
            assert_eq!(e.write(&[1,2]).unwrap(),0);
        }
    }
}

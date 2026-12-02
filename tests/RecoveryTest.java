package fr.bloquepub.app;
import java.io.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
public final class RecoveryTest {
 static int checks;
 static void ok(boolean b){if(!b)throw new AssertionError("Recovery "+(checks+1));checks++;}
 static void fails(Resolver r,byte[] q)throws Exception{try{r.resolve(q);throw new AssertionError("Expected failure");}catch(IOException expected){ok(true);}}
 public static void main(String[] args)throws Exception{
 byte[] q=NetworkTest.query();AtomicLong clock=new AtomicLong();AtomicInteger calls=new AtomicInteger();AtomicBoolean down=new AtomicBoolean(true);
 Resolver r=new Resolver(x->{calls.incrementAndGet();if(down.get())throw new IOException();return NetworkTest.answer(x,10);},clock::get);
 for(int i=0;i<3;i++)fails(r,q);ok(calls.get()==3);for(int i=0;i<20;i++)fails(r,q);ok(calls.get()==3);ok(!r.isHealthy());ok(!r.prolongedOutage());clock.set(5000);fails(r,q);ok(calls.get()==4);clock.set(30000);ok(r.prolongedOutage());down.set(false);r.resolve(q);ok(r.isHealthy());ok(!r.prolongedOutage());ok(calls.get()==5);r.resolve(q);ok(calls.get()==5);r.networkChanged();r.resolve(q);ok(calls.get()==6);
 DnsCache c=new DnsCache(2,8192,clock::get);c.put(q,NetworkTest.answer(q,2));clock.incrementAndGet();ok(DnsCache.u32(c.get(q),q.length+6)==1);clock.addAndGet(1000);ok(c.get(q)==null);c.put(q,NetworkTest.answer(q,0x80000000L));ok(c.size()==0);c.put(q,NetworkTest.answer(q,10));clock.decrementAndGet();ok(c.get(q)==null);
 AtomicInteger n=new AtomicInteger();CountDownLatch entered=new CountDownLatch(1),release=new CountDownLatch(1);Resolver racing=new Resolver(x->{if(n.incrementAndGet()<=3)throw new IOException();entered.countDown();try{release.await();}catch(InterruptedException e){throw new InterruptedIOException();}return NetworkTest.answer(x,5);},clock::get);for(int i=0;i<3;i++)fails(racing,q);clock.addAndGet(5000);ExecutorService pool=Executors.newSingleThreadExecutor();try{Future<byte[]> f=pool.submit(()->racing.resolve(q));ok(entered.await(2,TimeUnit.SECONDS));fails(racing,q);ok(n.get()==4);release.countDown();ok(f.get(2,TimeUnit.SECONDS)!=null);ok(racing.isHealthy());}finally{release.countDown();pool.shutdownNow();}
 Resolver servfail=new Resolver(x->Dns.error(x,Dns.question(x),2),clock::get);for(int i=0;i<5;i++)ok((servfail.resolve(q)[3]&15)==2);ok(servfail.isHealthy());
 System.out.println(checks+" assertions de reprise OK");
 }
}

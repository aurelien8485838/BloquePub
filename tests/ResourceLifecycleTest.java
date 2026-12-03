package fr.bloquepub.app;

import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public final class ResourceLifecycleTest {
    private static int checks;
    private static void ok(boolean b){checks++;if(!b)throw new AssertionError("resource lifecycle "+checks);}
    public static void main(String[] args)throws Exception{
        ok(UiRefresh.interval(false,false)==5000);ok(UiRefresh.interval(true,false)==2000);
        ok(UiRefresh.interval(true,true)==1000);ok(UiRefresh.interval(false,true)==1000);
        ProbeGate g=new ProbeGate();ok(g.phase()==ProbeGate.Phase.IDLE);ok(!g.stop());
        long invalid=g.arm();ok(g.phase()==ProbeGate.Phase.CANCELLED);ok(!g.baseline(invalid));
        g.start();long t=g.arm();ok(g.baseline(t));g.start();ok(!g.stop());ok(g.phase()==ProbeGate.Phase.ARMED);
        ok(g.stop());ok(g.phase()==ProbeGate.Phase.WAITING);ok(g.sample(t));ok(g.finish(t));ok(g.phase()==ProbeGate.Phase.DONE);
        g.start();ok(g.phase()==ProbeGate.Phase.DONE);long t2=g.arm();ok(g.baseline(t2));ok(g.stop());g.start();ok(g.phase()==ProbeGate.Phase.CANCELLED);ok(!g.sample(t2));
        long t3=g.arm();ok(g.baseline(t3));ok(g.stop());ok(g.sample(t3));g.start();ok(!g.finish(t3));
        long t4=g.arm();ok(!g.stop());ok(!g.baseline(t4));g.start();long t5=g.arm();long t6=g.arm();ok(!g.baseline(t5));ok(g.baseline(t6));
        ok(g.stop());ok(g.sample(t6));ok(g.finish(t6));
        // Notification before and during the condition check must not lose queued work.
        WorkerWake wake=new WorkerWake();AtomicBoolean pending=new AtomicBoolean(true);wake.signal();wake.await(pending::get,10000);ok(pending.get());
        for(int i=0;i<100;i++){
            WorkerWake w=new WorkerWake();AtomicBoolean queued=new AtomicBoolean();CountDownLatch entered=new CountDownLatch(1),done=new CountDownLatch(1);AtomicReference<Throwable> error=new AtomicReference<>();
            Thread waiter=new Thread(()->{try{w.await(()->{entered.countDown();return queued.get();},10000);}catch(Throwable e){error.set(e);}finally{done.countDown();}});waiter.start();
            try{ok(entered.await(2,TimeUnit.SECONDS));queued.set(true);w.signal();ok(done.await(2,TimeUnit.SECONDS));ok(error.get()==null);}finally{waiter.interrupt();waiter.join(2000);}
        }
        NetworkDiagnostics d=new NetworkDiagnostics();d.complete(0,true,false,1);d.complete(3,true,false,2);d.complete(2,false,false,3);ok(d.blocked()==2);ok(d.blocked()==d.snapshot().blocked());
        d.tcpPoll(4);d.tcpPoll(6);d.tcpPoll(4);ok(d.snapshot().tcpPolls[0]==2);ok(d.snapshot().tcpPolls[1]==1);long[] a=d.snapshot().tcpPolls;a[0]=100;ok(d.snapshot().tcpPolls[0]==2);
        // Verify a real worker immediately observes packets, even with a long idle timeout.
        CountDownLatch ready=new CountDownLatch(1),offered=new CountDownLatch(1);AtomicReference<Throwable> error=new AtomicReference<>();
        MultiTcpTest.Fake engine=new MultiTcpTest.Fake(){@Override public int offer(byte[] b){offered.countDown();return 1;}};
        TcpVpnWorker w=new TcpVpnWorker(4,engine,Runnable::run,q->q,b->{},()->true,error::set,()->System.nanoTime()/1000000,d,ready::countDown);
        try{ok(ready.await(3,TimeUnit.SECONDS));byte[] packet=MultiTcpTest.packet(4);ok(w.offer(packet,packet.length));ok(offered.await(2,TimeUnit.SECONDS));}finally{w.close();}
        ok(w.awaitStop(3000));ok(error.get()==null);
        System.out.println("Resource lifecycle and wake gate: "+checks+" assertions OK");
    }
}

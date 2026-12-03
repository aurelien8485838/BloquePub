package fr.bloquepub.app;
import java.io.*;
import java.util.concurrent.atomic.AtomicInteger;

public final class AuditCancellationTest {
    static int checks;
    static void ok(boolean b){if(!b)throw new AssertionError("Cancellation "+(checks+1));checks++;}
    public static void main(String[] args)throws Exception{
        byte[] q=NetworkTest.query();AtomicInteger calls=new AtomicInteger();
        Resolver r=new Resolver(x->{if(calls.incrementAndGet()==1)Thread.currentThread().interrupt();return NetworkTest.answer(x,10);},()->0L);
        boolean cancelled=false;
        try{r.resolve(q);}catch(IOException e){cancelled=true;}finally{Thread.interrupted();}
        ok(cancelled);ok(r.isHealthy());ok(r.resolve(q)!=null);ok(calls.get()==2);ok(r.resolve(q)!=null);ok(calls.get()==2);
        // A cancelled half-open probe must not permanently occupy the sole probe slot.
        AtomicInteger probes=new AtomicInteger();java.util.concurrent.atomic.AtomicLong clock=new java.util.concurrent.atomic.AtomicLong();
        Resolver p=new Resolver(x->{int n=probes.incrementAndGet();if(n<=3)throw new IOException();if(n==4)Thread.currentThread().interrupt();return NetworkTest.answer(x,10);},clock::get);
        for(int i=0;i<3;i++){try{p.resolve(q);throw new AssertionError();}catch(IOException e){ok(true);}}
        clock.set(5000);cancelled=false;try{p.resolve(q);}catch(IOException e){cancelled=true;}finally{Thread.interrupted();}
        ok(cancelled);ok(!p.isHealthy());ok(p.resolve(q)!=null);ok(probes.get()==5);ok(p.isHealthy());
        System.out.println("Audit cancellation: "+checks+" assertions OK");
    }
}

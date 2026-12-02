package fr.bloquepub.app;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** Exercises the actual shared service policy without Android, network or user data. */
public final class DnsPolicyTest {
    static int checks;
    static void ok(boolean b){if(!b)throw new AssertionError("policy "+(checks+1));checks++;}
    static byte[] query(String domain,int type,int id)throws IOException {
        ByteArrayOutputStream o=new ByteArrayOutputStream();
        o.write(new byte[]{(byte)(id>>>8),(byte)id,1,0,0,1,0,0,0,0,0,0});
        for(String label:domain.split("\\.")){byte[] b=label.getBytes(StandardCharsets.US_ASCII);o.write(b.length);o.write(b);}
        o.write(new byte[]{0,(byte)(type>>>8),(byte)type,0,1});return o.toByteArray();
    }
    static int code(byte[] r){return r[3]&15;}
    static byte[] answer(byte[] q){return Dns.error(q,Dns.question(q),0);}
    public static void main(String[] args)throws Exception {
        RuleParser.Parsed p=RuleParser.parseBoth(Files.newInputStream(Paths.get("app/src/main/assets/domains.txt")));
        AtomicReference<FilterIndex> rules=new AtomicReference<>(new FilterIndex(p.deny,p.allow));
        AtomicInteger calls=new AtomicInteger();AtomicLong clock=new AtomicLong();
        Resolver resolver=new Resolver(q->{calls.incrementAndGet();clock.addAndGet(5);return answer(q);},clock::get);
        NetworkDiagnostics stats=new NetworkDiagnostics();
        String[] controls={"example.com","example.org","wikipedia.org","www.wikipedia.org","service-public.fr","github.com","mozilla.org","www.mozilla.org","openstreetmap.org","www.openstreetmap.org"};
        for(int ch=0;ch<4;ch++){
            int before=calls.get();
            for(String domain:p.deny)for(String name:new String[]{domain,"sub."+domain})for(int type:new int[]{1,28,65}){
                byte[] q=query(name,type,42);byte[] r=DnsPolicy.resolve(q,n->rules.get().blocked(n),resolver,stats,ch,clock::get);
                ok(code(r)==3);ok(Dns.validResponse(q,r));
            }
            ok(calls.get()==before);
            for(String name:controls)for(int type:new int[]{1,28,65}){
                byte[] q=query(name,type,13);byte[] r=DnsPolicy.resolve(q,n->rules.get().blocked(n),resolver,stats,ch,clock::get);
                ok(code(r)==0);ok(Dns.validResponse(q,r));
            }
            ok(calls.get()==before+controls.length*3);
            long[] row=stats.snapshot().rows[ch];ok(row[0]==p.deny.size()*6+controls.length*3);ok(row[1]==p.deny.size()*6);ok(row[2]==0);
        }
        // Explicit exception and cache hit after policy changes.
        byte[] q=query("doubleclick.net",1,7);rules.set(new FilterIndex(p.deny,Set.of("doubleclick.net")));
        ok(code(DnsPolicy.resolve(q,n->rules.get().blocked(n),resolver,stats,0,clock::get))==0);
        Resolver cached=new Resolver(x->NetworkTest.answer(x,30),clock::get);
        byte[] a=query("example.com",1,5);DnsPolicy.resolve(a,n->rules.get().blocked(n),cached,stats,0,clock::get);
        rules.set(new FilterIndex(Set.of("example.com"),Set.of()));
        ok(code(DnsPolicy.resolve(a,n->rules.get().blocked(n),cached,stats,2,clock::get))==3);
        // New list installed while a resolution is in flight, both transport paths.
        for(int ch=0;ch<4;ch++){
            rules.set(new FilterIndex(Set.of(),Set.of()));
            final int channel=ch;
            CountDownLatch entered=new CountDownLatch(1),release=new CountDownLatch(1);
            Resolver delayed=new Resolver(x->{entered.countDown();try{if(!release.await(3,TimeUnit.SECONDS))throw new IOException("timeout");}catch(InterruptedException e){throw new InterruptedIOException();}return answer(x);},clock::get);
            ExecutorService pool=Executors.newSingleThreadExecutor();try{
                Future<byte[]> f=pool.submit(()->DnsPolicy.resolve(a,n->rules.get().blocked(n),delayed,stats,channel,clock::get));
                ok(entered.await(3,TimeUnit.SECONDS));rules.set(new FilterIndex(Set.of("example.com"),Set.of()));release.countDown();ok(code(f.get(3,TimeUnit.SECONDS))==3);
            }finally{release.countDown();pool.shutdownNow();}
        }
        rules.set(new FilterIndex(Set.of(),Set.of()));
        try{DnsPolicy.resolve(new byte[0],n->false,resolver,stats,0,clock::get);throw new AssertionError("invalid query");}catch(IOException expected){ok(true);}
        Resolver failure=new Resolver(x->Dns.error(x,Dns.question(x),2),clock::get);
        ok(code(DnsPolicy.resolve(a,n->false,failure,stats,0,clock::get))==2);ok(stats.snapshot().rows[0][2]==2);
        System.out.println("Shared DNS policy: "+checks+" assertions OK; "+p.deny.size()+" bundled domains; "+controls.length+" offline controls; four channels");
    }
}

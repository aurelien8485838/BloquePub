package fr.bloquepub.app;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.util.concurrent.atomic.*;

public final class SecurityFeedCoordinatorTest {
    static int checks;
    interface Attempt { void run() throws Exception; }
    static void ok(boolean b) { if (!b) throw new AssertionError("coordinator " + checks); checks++; }
    static void reject(Attempt a) throws Exception { try { a.run(); throw new AssertionError("accepted invalid update"); } catch (IOException e) { checks++; } }
    public static void main(String[] args) throws Exception {
        Path dir=Files.createTempDirectory("feed-coordinator-test");
        try {
            KeyPairGenerator g=KeyPairGenerator.getInstance("RSA"); g.initialize(2048); KeyPair k=g.generateKeyPair();
            byte[] a="first.example\nallow.example\n".getBytes(StandardCharsets.US_ASCII);
            byte[] b="second.example\n".getBytes(StandardCharsets.US_ASCII);
            byte[] ha=SecurityFeedStoreTest.hash(a), hb=SecurityFeedStoreTest.hash(b);
            byte[] sa=SecurityFeedStoreTest.sign(k,1,200,a), sb=SecurityFeedStoreTest.sign(k,2,300,b);
            AtomicLong now=new AtomicLong(100); AtomicInteger calls=new AtomicInteger(); AtomicReference<byte[]> body=new AtomicReference<>(a);
            SecurityFeedCoordinator.Download dl=(url,m)->{calls.incrementAndGet(); if(!url.equals("https://feed.example/list"))throw new AssertionError(); return body.get();};
            SecurityFeedCoordinator c=new SecurityFeedCoordinator(dir,"synthetic","https://feed.example/list",k.getPublic(),Set.of("ads.example"),Set.of("allow.example"),now::get,dl);
            reject(c::recover);
            long far=101+SecurityFeedManifest.MAX_REMAINING_MS;
            byte[] farSig=SecurityFeedStoreTest.sign(k,1,far,a);
            reject(()->c.update("synthetic",1,far,a.length,ha,farSig));ok(calls.get()==0);
            AtomicInteger preflightTicks=new AtomicInteger();
            SecurityFeedCoordinator expiredBeforeDownload=new SecurityFeedCoordinator(dir,"synthetic","https://feed.example/list",k.getPublic(),Set.of(),Set.of(),()->preflightTicks.getAndIncrement()==0?100:200,dl);
            reject(()->expiredBeforeDownload.update("synthetic",1,200,a.length,ha,sa));ok(calls.get()==0);
            reject(()->c.update("other",1,200,a.length,ha,sa)); ok(calls.get()==0);
            c.update("synthetic",1,200,a.length,ha,sa); ok(c.recover().blocked("first.example")); ok(c.recover().blocked("ads.example")); ok(!c.recover().blocked("allow.example"));
            reject(()->c.update("synthetic",1,200,a.length,ha,sa)); ok(calls.get()==1);
            body.set(b); reject(()->c.update("synthetic",2,300,b.length,hb,sa)); ok(calls.get()==1);
            body.set(a); reject(()->c.update("synthetic",2,300,b.length,hb,sb)); ok(c.recover().blocked("first.example"));
            body.set(b.clone()); body.get()[0]='x'; reject(()->c.update("synthetic",2,300,b.length,hb,sb));
            ok(c.recover().blocked("first.example"));
            SecurityFeedCoordinator expiring=new SecurityFeedCoordinator(dir,"synthetic","https://feed.example/list",k.getPublic(),Set.of(),Set.of(),now::get,(url,m)->{now.set(300); return b;});
            reject(()->expiring.update("synthetic",2,300,b.length,hb,sb)); now.set(100); ok(c.recover().blocked("first.example"));
            Thread.currentThread().interrupt(); try { reject(()->c.update("synthetic",2,300,b.length,hb,sb)); } finally { Thread.interrupted(); }
            body.set(b); c.update("synthetic",2,300,b.length,hb,sb); ok(c.recover().blocked("second.example")); ok(!c.recover().blocked("first.example"));
            SecurityFeedCoordinator reopened=new SecurityFeedCoordinator(dir,"synthetic","https://feed.example/list",k.getPublic(),Set.of(),Set.of(),now::get,dl); ok(reopened.recover().blocked("second.example"));
            SecurityFeedCoordinator.Candidate candidate = reopened.recoverCandidate();
            ok(candidate.manifest.sequence()==2); ok(candidate.manifest.expires()==300);
            ok(candidate.index.blocked("second.example")); ok(!candidate.index.blocked("first.example"));
            AtomicInteger ticks=new AtomicInteger();
            SecurityFeedCoordinator late=new SecurityFeedCoordinator(dir,"synthetic","https://feed.example/list",k.getPublic(),Set.of(),Set.of(),()->ticks.getAndIncrement()==0?100:300,dl);
            reject(late::recoverCandidate);
            AtomicInteger reads=new AtomicInteger();
            SecurityFeedCoordinator invalidClock=new SecurityFeedCoordinator(dir,"synthetic","https://feed.example/list",k.getPublic(),Set.of(),Set.of(),()->reads.getAndIncrement()==0?100:-1,dl);
            reject(invalidClock::recoverCandidate);
            // Hold the operation lock across download and publication, not just disk writes.
            byte[] third="third.example\n".getBytes(StandardCharsets.US_ASCII);
            byte[] h3=SecurityFeedStoreTest.hash(third), s3=SecurityFeedStoreTest.sign(k,3,400,third);
            AtomicInteger nestedCalls=new AtomicInteger();
            SecurityFeedCoordinator rival=new SecurityFeedCoordinator(dir,"synthetic","https://feed.example/list",k.getPublic(),Set.of(),Set.of(),now::get,(url,m)->{nestedCalls.incrementAndGet(); return third;});
            SecurityFeedCoordinator guarded=new SecurityFeedCoordinator(dir,"synthetic","https://feed.example/list",k.getPublic(),Set.of(),Set.of(),now::get,(url,m)->{
                try { rival.update("synthetic",3,400,third.length,h3,s3); throw new AssertionError("concurrent update admitted"); }
                catch(IOException expected) { if(nestedCalls.get()!=0) throw new AssertionError("concurrent download"); }
                return third;
            });
            guarded.update("synthetic",3,400,third.length,h3,s3); ok(nestedCalls.get()==0);
            AtomicInteger published=new AtomicInteger();
            guarded.publishCurrent(v->{ok(v.manifest.sequence()==3); ok(v.index.blocked("third.example")); published.incrementAndGet();
                try { rival.publishCurrent(x->{throw new AssertionError("nested publication admitted");}); throw new AssertionError("nested publication accepted"); }
                catch(IOException expected) { }
            });
            ok(published.get()==1);
            reject(()->guarded.publishCurrent(v->{throw new IOException("publisher failed");}));
            guarded.publishCurrent(v->published.incrementAndGet()); ok(published.get()==2);
            AtomicInteger finalTicks=new AtomicInteger();
            SecurityFeedCoordinator finalExpiry=new SecurityFeedCoordinator(dir,"synthetic","https://feed.example/list",k.getPublic(),Set.of(),Set.of(),()->finalTicks.getAndIncrement()<2?100:400,dl);
            reject(()->finalExpiry.publishCurrent(v->{throw new AssertionError("expired publication");}));
            now.set(400); reject(reopened::recover);
            reject(()->new SecurityFeedCoordinator(dir,"synthetic","http://feed.example/list",k.getPublic(),Set.of(),Set.of(),now::get,dl));
            System.out.println("SecurityFeedCoordinator: "+checks+" assertions OK");
        } finally { try (java.util.stream.Stream<Path> files=Files.walk(dir)) { for(Path p: (Iterable<Path>)files.sorted(Comparator.reverseOrder())::iterator) Files.deleteIfExists(p); } }
    }
}

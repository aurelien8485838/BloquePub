package fr.bloquepub.app;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.atomic.*;

public final class SecurityRulePublicationTest {
    private static int checks;
    interface Attempt { void run() throws Exception; }
    static void ok(boolean b) { if (!b) throw new AssertionError("publication " + checks); checks++; }
    static void reject(Attempt a) throws Exception {
        try { a.run(); throw new AssertionError("accepted invalid publication"); } catch (IOException expected) { checks++; }
    }
    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("rule-publication-test");
        try {
            KeyPairGenerator g = KeyPairGenerator.getInstance("RSA"); g.initialize(2048); KeyPair k = g.generateKeyPair();
            byte[] body = "malware.example\nallow.example\n".getBytes(StandardCharsets.US_ASCII);
            AtomicLong now = new AtomicLong(100);
            SecurityFeedCoordinator c = new SecurityFeedCoordinator(dir,"synthetic","https://feed.example/list",k.getPublic(),
                    Set.of("obsolete.example"),Set.of(),now::get,(url,m)->body);
            c.update("synthetic",1,200,body.length,SecurityFeedStoreTest.hash(body),SecurityFeedStoreTest.sign(k,1,200,body));
            SecurityRulePublication gate = new SecurityRulePublication("synthetic");
            SecurityRulePublication.Generation a = gate.beginBaseChange();
            SecurityRulePublication.Generation b = gate.beginBaseChange();
            reject(()->gate.installBase(a,Set.of("old.example"),Set.of()));
            Set<String> deny = new HashSet<>(Set.of("ads.example")), allow = new HashSet<>(Set.of("allow.example"));
            SecurityRulePublication.Inputs first = gate.installBase(b,deny,allow);
            deny.clear(); allow.clear();
            reject(()->gate.installBase(b,Set.of(),Set.of()));
            ok(gate.current().index.blocked("ads.example")); ok(gate.current().manifest==null);
            c.publishCurrent(gate,first);
            SecurityRulePublication.State initial = gate.current();
            ok(initial.index.blocked("malware.example")); ok(initial.index.blocked("ads.example"));
            ok(!initial.index.blocked("allow.example")); ok(!initial.index.blocked("obsolete.example"));
            ok(initial.manifest.sequence()==1); ok(initial.manifest.expires()==200);
            // Legacy candidates are not tied to an installed baseline.
            reject(()->gate.publish(first,c.recoverCandidate(),now.get())); ok(gate.current()==initial);
            SecurityRulePublication.Generation next = gate.beginBaseChange();
            reject(()->c.publishCurrent(gate,first)); ok(gate.current()==initial);
            SecurityRulePublication.Inputs second = gate.installBase(next,Set.of("newads.example"),Set.of("malware.example"));
            ok(gate.current().manifest==null); ok(!gate.current().index.blocked("ads.example"));
            reject(()->c.publishCurrent(gate,first));
            c.publishCurrent(gate,second);
            ok(!gate.current().index.blocked("malware.example")); ok(gate.current().index.blocked("allow.example"));
            ok(gate.current().index.blocked("newads.example")); ok(!gate.current().index.blocked("obsolete.example"));
            SecurityRulePublication other = new SecurityRulePublication("synthetic");
            other.installBase(other.beginBaseChange(),Set.of(),Set.of());
            reject(()->c.publishCurrent(other,second));
            SecurityRulePublication wrongSource = new SecurityRulePublication("different");
            SecurityRulePublication.Inputs wrongInputs = wrongSource.installBase(wrongSource.beginBaseChange(),Set.of(),Set.of());
            reject(()->c.publishCurrent(wrongSource,wrongInputs)); ok(wrongSource.current().manifest==null);
            SecurityRulePublication.State saved = gate.current();
            now.set(200); reject(()->c.publishCurrent(gate,second)); ok(gate.current()==saved);
            now.set(100); Thread.currentThread().interrupt();
            try { reject(()->c.publishCurrent(gate,second)); } finally { Thread.interrupted(); }
            ok(gate.current()==saved);
            // Change the baseline during reconstruction, before the final publication callback.
            AtomicInteger ticks = new AtomicInteger();
            SecurityFeedCoordinator racing = new SecurityFeedCoordinator(dir,"synthetic","https://feed.example/list",k.getPublic(),
                    Set.of(),Set.of(),()->{if(ticks.incrementAndGet()==3)gate.beginBaseChange();return 100;},(url,m)->body);
            reject(()->racing.publishCurrent(gate,second)); ok(gate.current()==saved);
            SecurityRulePublication.Inputs third = gate.installBase(gate.beginBaseChange(),Set.of(),Set.of());
            byte[] updated = "updated.example\n".getBytes(StandardCharsets.US_ASCII);
            SecurityFeedCoordinator newer = new SecurityFeedCoordinator(dir,"synthetic","https://feed.example/list",k.getPublic(),
                    Set.of(),Set.of(),now::get,(url,m)->updated);
            newer.update("synthetic",2,300,updated.length,SecurityFeedStoreTest.hash(updated),SecurityFeedStoreTest.sign(k,2,300,updated));
            newer.publishCurrent(gate,third); ok(gate.current().manifest.sequence()==2);
            Path oldDir = Files.createDirectory(dir.resolve("old"));
            SecurityFeedCoordinator older = new SecurityFeedCoordinator(oldDir,"synthetic","https://feed.example/list",k.getPublic(),
                    Set.of(),Set.of(),now::get,(url,m)->body);
            older.update("synthetic",1,200,body.length,SecurityFeedStoreTest.hash(body),SecurityFeedStoreTest.sign(k,1,200,body));
            SecurityRulePublication.Inputs fourth = gate.installBase(gate.beginBaseChange(),Set.of(),Set.of());
            reject(()->older.publishCurrent(gate,fourth)); ok(gate.current().manifest==null);
            // Same sequence with different signed content is rejected too.
            older.update("synthetic",2,300,body.length,SecurityFeedStoreTest.hash(body),SecurityFeedStoreTest.sign(k,2,300,body));
            reject(()->older.publishCurrent(gate,fourth)); ok(gate.current().manifest==null);
            newer.publishCurrent(gate,fourth); ok(gate.current().index.blocked("updated.example"));
            System.out.println("SecurityRulePublication: "+checks+" assertions OK");
        } finally { try (java.util.stream.Stream<Path> files=Files.walk(dir)) {
            for(Path p: (Iterable<Path>)files.sorted(Comparator.reverseOrder())::iterator) Files.deleteIfExists(p);
        } }
    }
}

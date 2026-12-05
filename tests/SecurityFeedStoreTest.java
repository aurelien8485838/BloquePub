package fr.bloquepub.app;
import java.io.*;
import java.nio.file.*;
import java.nio.channels.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.Comparator;

public final class SecurityFeedStoreTest {
    static int checks;
    interface Attempt { void run() throws Exception; }
    static void ok(boolean b) { if (!b) throw new AssertionError("store " + checks); checks++; }
    static void reject(Attempt a) throws Exception { try { a.run(); throw new AssertionError("accepted invalid record"); } catch (IOException e) { checks++; } }
    static byte[] hash(byte[] b) throws Exception { return MessageDigest.getInstance("SHA-256").digest(b); }
    static byte[] sign(KeyPair key,long seq,long expires,byte[] b) throws Exception {
        Signature s=Signature.getInstance("SHA256withRSA"); s.initSign(key.getPrivate());
        s.update(SecurityFeedManifest.canonical("synthetic",seq,expires,b.length,hash(b))); return s.sign();
    }
    public static void main(String[] args) throws Exception {
        Path dir=Files.createTempDirectory("feed-store-test");
        try {
            KeyPairGenerator g=KeyPairGenerator.getInstance("RSA"); g.initialize(2048); KeyPair k=g.generateKeyPair();
            SecurityFeedStore store=new SecurityFeedStore(dir,"synthetic",k.getPublic());
            byte[] a="first.example\n".getBytes(StandardCharsets.US_ASCII), b="second.example\n".getBytes(StandardCharsets.US_ASCII);
            byte[] sa=sign(k,1,200,a), sb=sign(k,2,300,b);
            ok(store.floor()==0); reject(()->store.load(100));
            long far=101+SecurityFeedManifest.MAX_REMAINING_MS;
            reject(()->store.commit(100,1,far,hash(a),sign(k,1,far,a),a));ok(store.floor()==0);
            // A valid record at the admission boundary retains its rollback floor even
            // if a later clock observation makes its remaining validity inadmissible.
            Path boundaryDir=Files.createDirectory(dir.resolve("boundary"));
            SecurityFeedStore boundary=new SecurityFeedStore(boundaryDir,"synthetic",k.getPublic());
            long edge=100+SecurityFeedManifest.MAX_REMAINING_MS;
            boundary.commit(100,1,edge,hash(a),sign(k,1,edge,a),a);
            ok(boundary.load(100).contains("first.example"));
            reject(()->boundary.load(99));ok(boundary.floor()==1);
            reject(()->boundary.load(edge));ok(boundary.floor()==1);
            store.commit(100,1,200,hash(a),sa,a); ok(store.floor()==1); ok(store.load(100).contains("first.example"));
            SecurityFeedStore reopened=new SecurityFeedStore(dir,"synthetic",k.getPublic());
            ok(reopened.floor()==1); reject(()->reopened.load(200)); ok(reopened.floor()==1);
            reject(()->reopened.commit(100,1,200,hash(a),sa,a));
            reject(()->reopened.commit(100,2,300,hash(b),sa,b));
            reject(()->reopened.commit(100,2,300,hash(a),sb,b));
            byte[] invalid="https://bad.example\n".getBytes(StandardCharsets.US_ASCII);
            reject(()->reopened.commit(100,2,300,hash(invalid),sign(k,2,300,invalid),invalid));
            ok(reopened.floor()==1); ok(reopened.load(100).contains("first.example"));
            Thread.currentThread().interrupt(); try { reject(()->reopened.commit(100,2,300,hash(b),sb,b)); } finally { Thread.interrupted(); }
            ok(reopened.floor()==1);
            Files.write(dir.resolve("security-stage-abandoned.tmp"),b);
            try (FileChannel c = FileChannel.open(dir.resolve("security-feed.lock"), StandardOpenOption.WRITE); FileLock l = c.lock()) {
                reject(()->reopened.commit(201,2,300,hash(b),sb,b));
                ok(store.floor()==1);
                ok(Files.exists(dir.resolve("security-stage-abandoned.tmp")));
            }
            reopened.commit(201,2,300,hash(b),sb,b);
            ok(!Files.exists(dir.resolve("security-stage-abandoned.tmp")));
            reject(()->store.commit(201,2,300,hash(b),sb,b)); ok(reopened.floor()==2); ok(reopened.load(201).contains("second.example")); ok(!reopened.load(201).contains("first.example"));
            reject(()->reopened.commit(201,1,200,hash(a),sa,a));
            byte[] third="third.example\n".getBytes(StandardCharsets.US_ASCII);
            byte[] h3=hash(third), s3=sign(k,3,400,third);
            SecurityFeedStore before=new SecurityFeedStore(dir,"synthetic",k.getPublic(), renamed->{if(!renamed)throw new IOException("injected before rename");});
            reject(()->before.commit(201,3,400,h3,s3,third));
            ok(reopened.floor()==2); ok(reopened.load(201).contains("second.example"));
            SecurityFeedStore after=new SecurityFeedStore(dir,"synthetic",k.getPublic(), renamed->{if(renamed)throw new IOException("injected after rename");});
            reject(()->after.commit(201,3,400,h3,s3,third));
            ok(reopened.floor()==3); ok(reopened.load(201).contains("third.example"));
            reject(()->reopened.commit(201,2,300,hash(b),sb,b));
            Path state=dir.resolve("security-feed.bin"); byte[] saved=Files.readAllBytes(state);
            Files.write(state,new byte[]{1,2}); reject(()->reopened.floor()); reject(()->reopened.commit(201,2,300,hash(b),sb,b));
            Files.write(state,saved); ok(reopened.floor()==3); saved[saved.length-1]^=1; Files.write(state,saved); reject(()->reopened.load(201));
            System.out.println("SecurityFeedStore: "+checks+" assertions OK");
        } finally { try (java.util.stream.Stream<Path> files=Files.walk(dir)) { for(Path p: (Iterable<Path>)files.sorted(Comparator.reverseOrder())::iterator) Files.deleteIfExists(p); } }
    }
}

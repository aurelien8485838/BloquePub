package fr.bloquepub.app;

import java.io.*;
import java.net.*;
import java.security.*;
import java.security.cert.Certificate;
import java.util.Arrays;
import javax.net.ssl.HttpsURLConnection;

public final class SecurityFeedTransportTest {
    static int checks;
    interface Attempt { void run() throws Exception; }
    static void ok(boolean b) { if (!b) throw new AssertionError("transport " + checks); checks++; }
    static void reject(Attempt a) throws Exception {
        try { a.run(); throw new AssertionError("accepted invalid transport"); }
        catch (IOException expected) { checks++; }
    }
    static final class Fake extends HttpsURLConnection {
        int status = 200, opens, closes, disconnects;
        String length, encoding;
        byte[] body;
        Fake(byte[] body) throws Exception { super(new URL("https://feed.example/list")); this.body=body; }
        public int getResponseCode(){return status;}
        public String getHeaderField(String name){return "Content-Length".equals(name)?length:"Content-Encoding".equals(name)?encoding:null;}
        public InputStream getInputStream(){opens++;return new ByteArrayInputStream(body){public void close(){closes++;}};}
        public void disconnect(){disconnects++;} public void connect(){} public boolean usingProxy(){return false;}
        public String getCipherSuite(){return "test";} public Certificate[] getLocalCertificates(){return null;} public Certificate[] getServerCertificates(){return null;}
    }
    public static void main(String[] args) throws Exception {
        String url="https://feed.example/list";
        ok(SecurityFeedTransport.authorized(url,url).toExternalForm().equals(url));
        reject(()->SecurityFeedTransport.authorized(url,"https://other.example/list"));
        for(String bad:new String[]{"http://feed.example/list","https://user@feed.example/list","https://feed.example:444/list","https://feed.example/list#x","https://feed.example/list?q=x","https://feed.example/a/../list","https://feed.example"})
            reject(()->SecurityFeedTransport.authorized(bad,bad));
        byte[] body="bad.example\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        byte[] hash=MessageDigest.getInstance("SHA-256").digest(body);
        KeyPairGenerator gen=KeyPairGenerator.getInstance("RSA");gen.initialize(2048);KeyPair key=gen.generateKeyPair();
        Signature signer=Signature.getInstance("SHA256withRSA");signer.initSign(key.getPrivate());signer.update(SecurityFeedManifest.canonical("synthetic",2,200,body.length,hash));
        SecurityFeedManifest manifest=SecurityFeedManifest.verify("synthetic",key.getPublic(),1,100,"synthetic",2,200,body.length,hash,signer.sign());
        Fake good=new Fake(body);good.length=Integer.toString(body.length);
        ok(Arrays.equals(body,SecurityFeedTransport.receive(good,manifest,new Net.Budget(1000))));
        ok(good.opens==1&&good.closes==1&&good.disconnects==1&&!good.getInstanceFollowRedirects()&&!good.getUseCaches());
        Fake redirect=new Fake(body);redirect.status=302;
        reject(()->SecurityFeedTransport.receive(redirect,manifest,new Net.Budget(1000)));ok(redirect.opens==0&&redirect.disconnects==1);
        Fake encoded=new Fake(body);encoded.encoding="gzip";
        reject(()->SecurityFeedTransport.receive(encoded,manifest,new Net.Budget(1000)));ok(encoded.opens==0&&encoded.disconnects==1);
        Fake mismatch=new Fake(body);mismatch.length="999";
        reject(()->SecurityFeedTransport.receive(mismatch,manifest,new Net.Budget(1000)));ok(mismatch.opens==0&&mismatch.disconnects==1);
        for(byte[] invalid:new byte[][]{Arrays.copyOf(body,body.length-1),Arrays.copyOf(body,body.length+1),new byte[body.length]}){
            Fake f=new Fake(invalid);reject(()->SecurityFeedTransport.receive(f,manifest,new Net.Budget(1000)));ok(f.closes==1&&f.disconnects==1);
        }
        Fake noLength=new Fake(body);ok(Arrays.equals(body,SecurityFeedTransport.receive(noLength,manifest,new Net.Budget(1000))));
        Fake expired=new Fake(body);java.util.concurrent.atomic.AtomicLong clock=new java.util.concurrent.atomic.AtomicLong();Net.Budget budget=new Net.Budget(1,clock::get);clock.set(1_000_000);
        reject(()->SecurityFeedTransport.receive(expired,manifest,budget));ok(expired.opens==0&&expired.disconnects==1);
        Fake interrupted=new Fake(body);Thread.currentThread().interrupt();try{reject(()->SecurityFeedTransport.receive(interrupted,manifest,new Net.Budget(1000)));}finally{Thread.interrupted();}ok(interrupted.disconnects==1);
        System.out.println("SecurityFeedTransport: "+checks+" assertions OK");
    }
}

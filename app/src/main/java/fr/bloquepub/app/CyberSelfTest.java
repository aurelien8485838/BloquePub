package fr.bloquepub.app;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.security.*;
import java.util.concurrent.atomic.*;

/** Independent bounded synthetic checks; no live rules, storage or network. */
final class CyberSelfTest {
    static final int EXPECTED=11;
    private CyberSelfTest() {}
    interface Attempt {void run()throws Exception;}
    private static void rejects(Attempt action)throws Exception {
        try{action.run();}catch(InterruptedIOException interrupted){throw interrupted;}catch(IOException expected){return;}
        throw new AssertionError("Expected rejection");
    }
    private static Set<String> domains()throws IOException{return SecurityDomainFeed.read(new ByteArrayInputStream("bad.example.test\n".getBytes(StandardCharsets.US_ASCII)));}
    private static FilterIndex merged()throws IOException{return SecurityDomainFeed.candidate(Collections.singleton("ads.example.test"),Collections.singleton("safe.bad.example.test"),domains());}
    /** Ephemeral synthetic key, never stored or used as a production trust anchor. */
    private static final class Fixture {
        final byte[] body="bad.example.test\n".getBytes(StandardCharsets.US_ASCII);
        final byte[] digest, signature;
        final PublicKey key;
        Fixture()throws Exception {
            RuleParser.checkInterrupted();
            KeyPairGenerator generator=KeyPairGenerator.getInstance("RSA");generator.initialize(2048);
            KeyPair pair=generator.generateKeyPair();RuleParser.checkInterrupted();
            key=pair.getPublic();digest=MessageDigest.getInstance("SHA-256").digest(body);
            Signature signer=Signature.getInstance("SHA256withRSA");signer.initSign(pair.getPrivate());
            signer.update(SecurityFeedManifest.canonical("synthetic",2,200,body.length,digest));signature=signer.sign();
        }
        SecurityFeedManifest verify(long floor,byte[] sig)throws IOException {
            return SecurityFeedManifest.verify("synthetic",key,floor,100,"synthetic",2,200,body.length,digest,sig);
        }
    }
    private static SecurityFeedRefresh staged()throws IOException {
        return new SecurityFeedRefresh(Collections.singleton("ads.example.test"),Collections.singleton("safe.bad.example.test"));
    }
    static SelfTest.Report run(){
        SelfTest.Report r=new SelfTest.Report();
        r.check("CYBER-PARSE",()->{SelfTest.require(domains().equals(Collections.singleton("bad.example.test")));return "Liste synthétique acceptée";});
        r.check("CYBER-PARSE-REJECT",()->{rejects(()->SecurityDomainFeed.read(new ByteArrayInputStream("https://bad.example.test\n".getBytes(StandardCharsets.US_ASCII))));return "Entrée hors format refusée";});
        r.check("CYBER-FILTER",()->{FilterIndex i=merged();SelfTest.require(i.blocked("ads.example.test")&&i.blocked("sub.bad.example.test")&&!i.blocked("notbad.example.test"));return "Fusion et frontières de suffixe";});
        r.check("CYBER-EXCEPTION",()->{FilterIndex i=merged();SelfTest.require(!i.blocked("safe.bad.example.test")&&!i.blocked("sub.safe.bad.example.test")&&i.blocked("bad.example.test"));return "Exceptions prioritaires";});
        r.check("CYBER-EXPIRY",()->{SecurityFeedManifest.requireFresh(200,100);rejects(()->SecurityFeedManifest.requireFresh(200,200));return "Expiration refusée";});
        r.check("CYBER-CACHE",()->{
            AtomicReference<SecurityRulePublication.State> state=new AtomicReference<>(SecurityRulePublication.State.plain(new FilterIndex(Collections.emptySet(),Collections.emptySet()),true,false));
            AtomicInteger calls=new AtomicInteger(); Resolver resolver=new Resolver(q->{calls.incrementAndGet();return SelfTest.answer(q);},()->0L,()->state.get().generation());
            NetworkDiagnostics stats=new NetworkDiagnostics();byte[] q=SelfTest.query("bad.example.test",1);
            for(int c=0;c<4;c++)SelfTest.require((DnsPolicy.resolveCurrent(q,state::get,resolver,stats,c,()->0L)[3]&15)==0);
            SelfTest.require(calls.get()==1);state.set(SecurityRulePublication.State.plain(merged(),true,false));
            for(int c=0;c<4;c++)SelfTest.require((DnsPolicy.resolveCurrent(q,state::get,resolver,stats,c,()->0L)[3]&15)==3);
            SelfTest.require(calls.get()==1);return "Cache ancien sans contournement sur quatre canaux logiques";
        });
        // A shared fixture is initialized within a reported check, not before cancellation handling.
        final Fixture[] fixture=new Fixture[1];
        r.check("CYBER-SIGNATURE",()->{
            Fixture f=new Fixture();fixture[0]=f;
            byte[] wire=SecurityManifestWire.encode("synthetic",2,200,f.body.length,f.digest,f.signature);
            SecurityManifestWire.Declaration d=SecurityManifestWire.decode(wire);
            SecurityFeedManifest m=SecurityFeedManifest.verify("synthetic",f.key,1,100,d.source,d.sequence,d.expires,d.length,d.digest(),d.signature());
            SelfTest.require(m.sequence()==2&&m.length()==f.body.length&&MessageDigest.isEqual(m.digest(),f.digest));
            return "Manifeste synthétique signé et décodé";
        });
        r.check("CYBER-SIGNATURE-REJECT",()->{
            Fixture f=fixture[0];SelfTest.require(f!=null);byte[] altered=f.signature.clone();altered[0]^=1;
            rejects(()->f.verify(1,altered));
            rejects(()->SecurityFeedManifest.verify("other",f.key,1,100,"synthetic",2,200,f.body.length,f.digest,f.signature));
            return "Signature altérée et source inattendue refusées";
        });
        r.check("CYBER-SEQUENCE",()->{
            Fixture f=fixture[0];SelfTest.require(f!=null);f.verify(1,f.signature);
            rejects(()->f.verify(2,f.signature));rejects(()->f.verify(3,f.signature));
            return "Séquence égale ou inférieure au plancher fourni refusée";
        });
        r.check("CYBER-INTEGRITY",()->{
            Fixture f=fixture[0];SelfTest.require(f!=null);SecurityFeedManifest m=f.verify(1,f.signature);
            SecurityFeedRefresh stage=staged();FilterIndex before=stage.active();byte[] altered=f.body.clone();altered[0]='x';
            rejects(()->stage.refresh(new ByteArrayInputStream(altered),m.length(),m.digest()));
            rejects(()->stage.refresh(new ByteArrayInputStream(Arrays.copyOf(f.body,f.body.length-1)),m.length(),m.digest()));
            SelfTest.require(stage.active()==before);return "Contenu altéré ou tronqué refusé, index préservé";
        });
        r.check("CYBER-REFRESH-RECOVERY",()->{
            Fixture f=fixture[0];SelfTest.require(f!=null);SecurityFeedManifest m=f.verify(1,f.signature);
            SecurityFeedRefresh stage=staged();FilterIndex before=stage.active();
            rejects(()->stage.refresh(new ByteArrayInputStream(f.body){@Override public void close()throws IOException{throw new IOException("Synthetic close failure");}},m.length(),m.digest()));
            SelfTest.require(stage.active()==before);stage.refresh(new ByteArrayInputStream(f.body),m.length(),m.digest());
            SelfTest.require(stage.active()!=before&&stage.active().blocked("bad.example.test")&&stage.active().blocked("ads.example.test")&&!stage.active().blocked("safe.bad.example.test"));
            return "Nouvel essai en mémoire après échec de fermeture";
        });
        return r;
    }
    static String report(SelfTest.Report r){return "Pépouze — Autotests cyberprotection DNS (format 1)\nScénarios synthétiques locaux, sans réseau ni règles actives. Clé de test éphémère, aucun stockage persistant ; contrôle de séquence sur plancher fourni. Ne prouve ni le passage TUN, ni la protection réelle, ni l’absence d’infection.\nEntrées : "+r.snapshot().size()+" / "+EXPECTED+"\n"+r.text();}
}

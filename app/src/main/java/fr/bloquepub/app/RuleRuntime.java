package fr.bloquepub.app;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.nio.file.Path;
import java.security.PublicKey;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.function.LongSupplier;

/** Shared baseline lifecycle. The production constructor has no trusted security provider.
 * Configured construction is reserved for an explicitly qualified, fixed trust configuration.
 * Reads never take the writer lock or perform disk/network I/O. */
final class RuleRuntime {
    interface Persist { void commit() throws IOException; }
    private final SecurityRulePublication gate;
    private final SecurityFeedCoordinator coordinator;
    private final LongSupplier clock;
    private boolean replacing;
    // Retained only in explicitly configured runtimes; never in the historical production path.
    private SecurityRulePublication.Inputs installed;
    private volatile SecurityRulePublication.State ordinary=SecurityRulePublication.State.plain(
            new FilterIndex(Collections.emptySet(),Collections.emptySet()),false,false);

    RuleRuntime(){gate=null;coordinator=null;clock=null;}

    RuleRuntime(Path directory,String source,String endpoint,PublicKey key,LongSupplier clock)throws IOException {
        this(directory,source,endpoint,key,clock,(url,manifest)->SecurityFeedTransport.download(url,url,manifest));
    }

    RuleRuntime(Path directory,String source,String endpoint,PublicKey key,LongSupplier clock,
                SecurityFeedCoordinator.Download download)throws IOException {
        this.clock=Objects.requireNonNull(clock);
        gate=new SecurityRulePublication(source,endpoint,key);
        coordinator=new SecurityFeedCoordinator(directory,source,endpoint,key,Collections.emptySet(),Collections.emptySet(),clock,download);
    }

    SecurityRulePublication.State current(){return gate==null?ordinary:gate.current(clock);}

    /** All writers pass through this method. The input sets belong exclusively to the caller
     * until return. Only configured runtimes retain immutable inputs for security refresh. */
    synchronized void replaceBase(Set<String> deny,Set<String> allow,boolean downloaded,Persist persist)throws IOException {
        Objects.requireNonNull(persist);RuleParser.checkInterrupted();
        if(replacing)throw new IOException("Reentrant rule publication");
        replacing=true;
        try{replaceBaseLocked(deny,allow,downloaded,persist);}finally{replacing=false;}
    }

    private void replaceBaseLocked(Set<String> deny,Set<String> allow,boolean downloaded,Persist persist)throws IOException {
        if(gate==null){
            FilterIndex index=new FilterIndex(deny,allow);
            RuleParser.checkInterrupted();
            persist.commit();
            ordinary=SecurityRulePublication.State.plain(index,true,downloaded);
            return;
        }
        // Observe expiry before preparing a replacement, preserving an otherwise active state.
        gate.current(clock);
        installed=null;
        SecurityRulePublication.Inputs inputs=gate.prepareBase(gate.beginBaseChange(),deny,allow,downloaded);
        RuleParser.checkInterrupted();
        boolean[] attempted={false};
        try {
            coordinator.installProtectedBase(gate,inputs,()->{
                attempted[0]=true;
                persist.commit();
            });
        }catch(IOException unavailable){
            // Never retry a persistence callback, silently drop active protection, or hide cancellation.
            if(attempted[0]||unavailable instanceof InterruptedIOException||Thread.currentThread().isInterrupted()
                    ||gate.current(clock).manifest!=null)throw unavailable;
            RuleParser.checkInterrupted();
            persist.commit();
            gate.installBase(inputs,SecurityRulePublication.Protection.UNAVAILABLE);
        }
        installed=inputs;
    }
    /** Explicit refresh only for an approved configuration and a successfully installed baseline. */
    synchronized void refreshSecurity(String source,long sequence,long expires,int length,
                                      byte[] digest,byte[] signature)throws IOException {
        RuleParser.checkInterrupted();
        if(replacing||coordinator==null||installed==null)throw new IOException("Security refresh unavailable");
        replacing=true;
        try{coordinator.updateCurrent(gate,installed,source,sequence,expires,length,digest,signature);}
        finally{replacing=false;}
    }

    /** Untrusted transport bytes are decoded before entering the existing authenticated update path. */
    void refreshSecurity(byte[] envelope)throws IOException {
        RuleParser.checkInterrupted();
        SecurityManifestWire.Declaration d=SecurityManifestWire.decode(envelope);
        refreshSecurity(d.source,d.sequence,d.expires,d.length,d.digest(),d.signature());
    }

    /** Explicit reconciliation after a possibly committed refresh. Never downloads or rewrites
     * the baseline; reauthenticates disk and checks the exact installed generation. */
    synchronized void recoverSecurity() throws IOException {
        RuleParser.checkInterrupted();
        if(replacing||coordinator==null||installed==null)throw new IOException("Security recovery unavailable");
        replacing=true;
        try{coordinator.publishCurrent(gate,installed);}
        finally{replacing=false;}
    }

}

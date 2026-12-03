package fr.bloquepub.app;
import java.io.*;
import java.util.function.LongSupplier;

/** Network-scoped cache and bounded outage circuit. No network I/O under lock. */
public final class Resolver {
    public interface Upstream {byte[] resolve(byte[] query)throws IOException;}
    private final DnsCache cache;
    private volatile NetworkDiagnostics diagnostics;
    public synchronized void diagnostics(NetworkDiagnostics d){diagnostics=d;cache.reportOccupancy(d);}
    private final Upstream upstream;
    private final LongSupplier clock;
    private long epoch, firstFailure=-1, retryAt;
    private int failures;
    private boolean probe;
    public Resolver(Upstream upstream,LongSupplier clock){this.upstream=upstream;this.clock=clock;cache=new DnsCache(256,512*1024,clock);}
    private void reset(){failures=0;firstFailure=-1;retryAt=0;probe=false;}
    public synchronized void networkChanged(){epoch++;cache.clear();cache.reportOccupancy(diagnostics);reset();}
    public synchronized boolean isHealthy(){return failures==0;}
    public synchronized boolean prolongedOutage(){return failures>=3&&firstFailure>=0&&clock.getAsLong()-firstFailure>=30000;}
    public byte[] resolve(byte[] q)throws IOException{
        if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
        long current; boolean probing;
        synchronized(this){current=epoch;byte[] hit=cache.get(q,diagnostics);if(hit!=null)return hit;
            probing=failures>=3;
            if(probing&&(probe||clock.getAsLong()<retryAt))throw new IOException("Résolveurs temporairement indisponibles");
            if(probing)probe=true;
        }
        byte[] r;long started=clock.getAsLong();boolean valid=false;NetworkDiagnostics observed=diagnostics;
        try{r=upstream.resolve(q);if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();if(!Dns.validResponse(q,r))throw new IOException("Réponse DNS invalide");valid=true;}
        catch(IOException | RuntimeException e){synchronized(this){if(current==epoch){if(probing)probe=false;if(!Thread.currentThread().isInterrupted()){long now=clock.getAsLong();if(failures==0)firstFailure=now;failures=Math.min(100,failures+1);if(failures>=3)retryAt=now+5000;}}}throw new IOException("Échec de résolution",e);}
        finally{if(observed!=null)observed.upstream(valid,Math.max(0,clock.getAsLong()-started));}
        synchronized(this){if(current!=epoch)throw new IOException("Réseau modifié");if(Thread.currentThread().isInterrupted()){if(probing)probe=false;throw new InterruptedIOException();}reset();cache.put(q,r);cache.reportOccupancy(diagnostics);}return r;
    }
}

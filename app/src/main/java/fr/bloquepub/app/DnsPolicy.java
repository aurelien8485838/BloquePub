package fr.bloquepub.app;

import java.io.IOException;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

/** Shared UDP/TCP policy. No query history, no platform dependency. */
final class DnsPolicy {
    private DnsPolicy() {}
    static byte[] resolve(byte[] query, Predicate<String> blocked, Resolver resolver,
                          NetworkDiagnostics stats, int channel, LongSupplier clock) throws IOException {
        long start=clock.getAsLong(); boolean denied=false, failed=true;
        try {
            Dns.Question q=Dns.question(query);
            if(q==null)throw new IOException("Requête DNS invalide");
            denied=blocked.test(q.name);
            byte[] response;
            if(denied)response=Dns.error(query,q,3);
            else {
                response=resolver.resolve(query);
                // A new filter snapshot can become active during HTTPS I/O. Recheck
                // before returning the answer (including a cache hit). No atomicity
                // is claimed between this decision and the later TUN write.
                denied=blocked.test(q.name);
                if(denied)response=Dns.error(query,q,3);
            }
            failed=response==null||response.length<12||(response[3]&15)==2||(response[3]&15)==5;
            return response;
        } finally {stats.complete(channel,denied,failed,clock.getAsLong()-start);}
    }
}

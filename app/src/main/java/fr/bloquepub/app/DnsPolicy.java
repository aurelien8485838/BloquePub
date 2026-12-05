package fr.bloquepub.app;

import java.io.IOException;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Shared UDP/TCP policy. No query history, no platform dependency. */
final class DnsPolicy {
    private DnsPolicy() {}
    /** One immutable index and its identity, never two independently sampled values. */
    interface RuleView {
        Object generation();
        boolean blocked(String name);
    }

    /** Production path: bind both cache/upstream and final decision to one rule generation.
     * A change that now denies returns NXDOMAIN; any other change requires a client retry.
     * No lock is held during network I/O or TUN output. */
    static byte[] resolveCurrent(byte[] query, Supplier<? extends RuleView> rules, Resolver resolver,
                                 NetworkDiagnostics stats, int channel, LongSupplier clock) throws IOException {
        long start=clock.getAsLong(); boolean denied=false, failed=true;
        try {
            Dns.Question q=Dns.question(query);
            if(q==null)throw new IOException("Requête DNS invalide");
            Object generation;
            {
                RuleView initial=rules.get();
                generation=initial.generation();
                denied=initial.blocked(q.name);
            }
            byte[] response;
            if(denied)response=Dns.error(query,q,3);
            else {
                try {response=resolver.resolve(query,generation);}
                catch(Resolver.RulesChangedException changed){
                    denied=rules.get().blocked(q.name);
                    if(!denied)throw changed;
                    failed=false;
                    return Dns.error(query,q,3);
                }
            }
            RuleView latest=rules.get();
            if(latest.generation()!=generation){
                denied=latest.blocked(q.name);
                if(!denied)throw new Resolver.RulesChangedException();
                response=Dns.error(query,q,3);
            }
            failed=response==null||response.length<12||(response[3]&15)==2||(response[3]&15)==5;
            return response;
        } finally {stats.complete(channel,denied,failed,clock.getAsLong()-start);}
    }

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
                try {response=resolver.resolve(query);}
                catch(Resolver.RulesChangedException changed){
                    // Discard the old-generation answer. If the current policy now
                    // denies the domain, return that decision instead of SERVFAIL.
                    denied=blocked.test(q.name);
                    if(!denied)throw changed;
                    failed=false;
                    return Dns.error(query,q,3);
                }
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

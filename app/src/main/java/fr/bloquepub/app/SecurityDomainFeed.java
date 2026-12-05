package fr.bloquepub.app;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Strict deny-only input for a future approved security feed. No I/O beyond the supplied stream. */
final class SecurityDomainFeed {
    static final int MAX_BYTES=4*1024*1024, MAX_DOMAINS=100000;
    private SecurityDomainFeed() {}

    /** ASCII domain per line, optional full-line # comments; malformed input rejects the entire feed. */
    static Set<String> read(InputStream input) throws IOException {
        Set<String> domains=new HashSet<>();
        try(InputStream in=new BufferedInputStream(input)) {
            byte[] line=new byte[254]; int used=0,total=0; boolean cr=false;
            for(int b;(b=in.read())!=-1;) {
                RuleParser.checkInterrupted();
                if(++total>MAX_BYTES)throw new IOException("Security feed too large");
                if(b=='\n') { accept(line,used,domains);used=0;cr=false;continue; }
                if(cr)throw new IOException("Invalid security feed newline");
                if(b=='\r'){cr=true;continue;}
                if(b<32||b>126||used==line.length)throw new IOException("Invalid security feed line");
                line[used++]=(byte)b;
            }
            RuleParser.checkInterrupted();
            if(cr)throw new IOException("Invalid security feed newline");
            accept(line,used,domains);
        }
        if(domains.isEmpty())throw new IOException("Empty security feed");
        return Collections.unmodifiableSet(domains);
    }
    private static void accept(byte[] bytes,int size,Set<String> domains)throws IOException {
        if(size==0||bytes[0]=='#')return;
        String s=new String(bytes,0,size,StandardCharsets.US_ASCII);
        String n=RuleParser.domain(s);
        if(n==null||s.indexOf('_')>=0||!s.equalsIgnoreCase(n)||!n.substring(n.lastIndexOf('.')+1).matches("[a-z][a-z0-9-]*"))
            throw new IOException("Invalid security feed domain");
        domains.add(n);
        if(domains.size()>MAX_DOMAINS)throw new IOException("Too many security domains");
    }
    /** Build against the current unpublished advertising rules and exceptions.
     * Only authenticated, parsed security domains may be supplied by production callers. */
    static FilterIndex candidate(RuleParser.Parsed current,RuleParser.Parsed builtIn,String user,Set<String> security)throws IOException {
        if(security==null||security.isEmpty())throw new IOException("Missing security domains");
        current.mergeRules(builtIn,user);
        return candidate(current.deny,current.allow,security);
    }
    /** Exact union capacity without allocating a merged set or building a disposable index.
     * Inputs must be normalized, stable sets owned by the caller. */
    static void validateCapacity(Set<String> base,Set<String> exceptions,Set<String> security)throws IOException {
        RuleParser.checkInterrupted();
        if(base.size()>RuleParser.MAX_RULES||security.size()>MAX_DOMAINS||exceptions.size()>RuleParser.MAX_RULES)
            throw new IOException("Security candidate too large");
        int count=base.size();
        for(String domain:security){
            RuleParser.checkInterrupted();
            if(!base.contains(domain)&&++count>RuleParser.MAX_RULES)
                throw new IOException("Security candidate too large");
        }
        RuleParser.checkInterrupted();
    }
    /** Stage an independent candidate index; exceptions retain absolute priority. */
    static FilterIndex candidate(Set<String> base,Set<String> exceptions,Set<String> security)throws IOException {
        validateCapacity(base,exceptions,security);
        Set<String> merged=new HashSet<>(base);
        for(String domain:security){RuleParser.checkInterrupted();merged.add(domain);if(merged.size()>RuleParser.MAX_RULES)throw new IOException("Security candidate too large");}
        FilterIndex result=new FilterIndex(merged,exceptions);
        RuleParser.checkInterrupted();return result;
    }
}

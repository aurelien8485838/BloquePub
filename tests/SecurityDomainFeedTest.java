package fr.bloquepub.app;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
public final class SecurityDomainFeedTest {
    static int checks;
    static void ok(boolean b){if(!b)throw new AssertionError("security feed "+checks);checks++;}
    static Set<String> read(String s)throws IOException{return SecurityDomainFeed.read(new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8)));}
    static void reject(String s)throws Exception{try{read(s);throw new AssertionError("accepted malformed feed");}catch(IOException expected){ok(true);}}
    public static void main(String[] args)throws Exception{
        Set<String> f=read("# synthetic\r\nBAD.example\r\nbad.example\nother.example");
        ok(f.equals(Set.of("bad.example","other.example")));
        try{f.add("x.example");throw new AssertionError();}catch(UnsupportedOperationException expected){ok(true);}
        for(String s:new String[]{"", "# comment", "@@||bad.example^", "||bad.example^", "0.0.0.0 bad.example", "https://bad.example", "bad.example/path", "bad.example ", "LOCALHOST.localdomain", "bad.example.", "bad..example", "-bad.example", "bad-.example", "bad_example.test", "127.0.0.1", "bad.123", "bad.éxample", "bad.example\r", "bad.example\rX", "bad.example\u0000", "x".repeat(255)})reject(s);
        reject("bad.example\n@@||other.example^");
        Set<String> base=Set.of("ads.example"),allow=Set.of("safe.bad.example");
        FilterIndex idx=SecurityDomainFeed.candidate(base,allow,f);
        ok(idx.blocked("ads.example"));ok(idx.blocked("bad.example"));ok(idx.blocked("sub.bad.example"));ok(!idx.blocked("safe.bad.example"));ok(!idx.blocked("sub.safe.bad.example"));ok(!idx.blocked("notbad.example"));ok(!idx.blocked("bad.example.other"));ok(base.size()==1);
        RuleParser.Parsed builtIn=RuleParser.parseBoth(new ByteArrayInputStream("builtin.example\n@@||safe.bad.example^\n".getBytes(StandardCharsets.US_ASCII)));
        RuleParser.Parsed current=RuleParser.parseBoth(new ByteArrayInputStream("ads.example\n@@||other.example^\n".getBytes(StandardCharsets.US_ASCII)));
        FilterIndex combined=SecurityDomainFeed.candidate(current,builtIn,"user.bad.example",f);
        ok(combined.blocked("builtin.example"));ok(combined.blocked("ads.example"));ok(combined.blocked("bad.example"));
        ok(!combined.blocked("safe.bad.example"));ok(!combined.blocked("other.example"));ok(!combined.blocked("user.bad.example"));
        ok(!current.deny.contains("bad.example"));
        try{SecurityDomainFeed.candidate(current,builtIn,"",Set.of());throw new AssertionError();}catch(IOException expected){ok(true);}
        try{Thread.currentThread().interrupt();read("bad.example");throw new AssertionError();}catch(InterruptedIOException expected){ok(true);}finally{Thread.interrupted();}
        // A real full-sized set: overlapping entries do not consume additional capacity.
        Set<String> full=new HashSet<>();
        for(int i=0;i<RuleParser.MAX_RULES;i++)full.add("d"+i+".example");
        SecurityDomainFeed.validateCapacity(full,allow,Set.of("d0.example","d1.example"));ok(true);
        try{SecurityDomainFeed.validateCapacity(full,allow,Set.of("d0.example","extra.example"));throw new AssertionError();}catch(IOException expected){ok(true);}
        full.remove("d1.example");
        SecurityDomainFeed.validateCapacity(full,allow,Set.of("d0.example","extra.example"));ok(true);
        ok(full.size()==RuleParser.MAX_RULES-1&&!full.contains("extra.example"));
        try{Thread.currentThread().interrupt();SecurityDomainFeed.validateCapacity(full,allow,f);throw new AssertionError();}catch(InterruptedIOException expected){ok(true);}finally{Thread.interrupted();}
        System.out.println("SecurityDomainFeed: "+checks+" assertions OK");
    }
}

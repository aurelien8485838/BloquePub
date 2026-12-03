package fr.bloquepub.app;
import java.util.Arrays;
public final class AuditDnsEnvelopeTest {
    private static int checks;
    private static void ok(boolean b,String description){if(!b)throw new AssertionError(description+" (#"+(checks+1)+")");checks++;}
    public static void main(String[] args){
        byte[] q=NetworkTest.query();
        ok(Dns.question(q)!=null,"normal question");
        ok(Dns.question(Arrays.copyOf(q,q.length+1))==null,"unannounced trailing byte");
        for(int p:new int[]{6,8,10}){byte[] b=q.clone();Dns.put(b,p,1);ok(Dns.question(b)==null,"missing record section "+p);}
        byte[] edns=Arrays.copyOf(q,q.length+11);Dns.put(edns,10,1);Dns.put(edns,q.length+1,41);Dns.put(edns,q.length+3,1232);
        ok(Dns.question(edns)!=null,"valid EDNS");ok(Dns.udpSize(edns)==1232,"EDNS size");
        for(int len=q.length;len<edns.length;len++)ok(Dns.question(Arrays.copyOf(edns,len))==null,"truncated EDNS "+len);
        byte[] invalid=edns.clone();Dns.put(invalid,q.length+9,1);ok(Dns.question(invalid)==null,"incorrect RDLENGTH");
        byte[] rr=NetworkTest.answer(q,10);rr[2]=1;rr[3]=0;ok(Dns.question(rr)!=null,"well formed record envelope, not semantic validation");
        byte[] malformed=Arrays.copyOf(rr,rr.length-1);ok(Dns.question(malformed)==null,"truncated RDATA");
        ok(Dns.validResponse(q,NetworkTest.answer(q,10)),"normal response");
        ok(!Dns.validResponse(Arrays.copyOf(q,q.length+1),NetworkTest.answer(q,10)),"malformed original question");
        System.out.println("Audit DNS envelope: "+checks+" assertions OK");
    }
}

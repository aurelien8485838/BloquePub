package fr.bloquepub.app;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

/** Portable, bounded diagnostics: no live rule changes, no live tunnel writes. */
final class SelfTest {
    enum Status { PASS, FAIL, SKIP, INFO }
    interface Check { String run() throws Exception; }
    static final class Report {
        final StringBuilder body=new StringBuilder();
        int pass,fail,skip;
        void add(String id,Status status,String detail){
            if(status==Status.PASS)pass++;else if(status==Status.FAIL)fail++;else if(status==Status.SKIP)skip++;
            body.append(id).append(" | ").append(status).append(" | ").append(detail).append('\n');
        }
        void check(String id,Check test){
            if(Thread.currentThread().isInterrupted()){add(id,Status.SKIP,"Annulé");return;}
            long start=System.nanoTime();
            try{add(id,Status.PASS,test.run()+" ("+(System.nanoTime()-start)/1000000+" ms)");}
            catch(Exception|LinkageError|AssertionError e){add(id,Status.FAIL,e.getClass().getSimpleName());}
        }
        String text(){return "Automatique : "+pass+" PASS / "+fail+" FAIL / "+skip+" SKIP\n"+body;}
    }
    static void require(boolean value)throws IOException{if(!value)throw new IOException("Assertion");}
    static byte[] query(String name,int type)throws IOException{
        ByteArrayOutputStream o=new ByteArrayOutputStream();
        o.write(new byte[]{12,34,1,0,0,1,0,0,0,0,0,0});
        for(String label:name.split("\\.")){byte[] b=label.getBytes(StandardCharsets.US_ASCII);o.write(b.length);o.write(b);}
        o.write(new byte[]{0,(byte)(type>>>8),(byte)type,0,1});return o.toByteArray();
    }
    static byte[] answer(byte[] q){byte[] r=Arrays.copyOf(Dns.error(q,Dns.question(q),0),q.length+16);Dns.put(r,6,1);int i=q.length;r[i]=(byte)0xc0;r[i+1]=12;Dns.put(r,i+2,1);Dns.put(r,i+4,1);Dns.put(r,i+8,30);Dns.put(r,i+10,4);r[i+12]=(byte)192;r[i+14]=2;r[i+15]=1;return r;}
    static byte[] packet(int family,byte[] q){
        int h=family==4?20:40;byte[] b=new byte[h+8+q.length];byte[] server=family==4?Packet.SERVER:Packet.SERVER6;
        int src=family==4?12:8,dst=family==4?16:24;System.arraycopy(server,0,b,src,server.length);b[src+server.length-1]=1;System.arraycopy(server,0,b,dst,server.length);
        if(family==4){b[0]=0x45;Dns.put(b,2,b.length);b[8]=64;b[9]=17;Dns.put(b,10,Packet.checksum(b,0,h,0));}else{b[0]=0x60;Dns.put(b,4,b.length-h);b[6]=17;b[7]=64;}
        Dns.put(b,h,49152);Dns.put(b,h+2,53);Dns.put(b,h+4,8+q.length);System.arraycopy(q,0,b,h+8,q.length);int sum=17+8+q.length;for(int i=src;i<dst+server.length;i+=2)sum+=Dns.u16(b,i);int c=Packet.checksum(b,h,8+q.length,sum);Dns.put(b,h+6,c==0?65535:c);return b;
    }
    static void offline(Report r,RuleParser.Parsed rules,Predicate<String> live){
        FilterIndex index=new FilterIndex(rules.deny,rules.allow);
        r.check("FILTER-BUILTIN",()->{require(!rules.deny.isEmpty());int n=0;for(String d:rules.deny){require(index.blocked(d)&&index.blocked("sub."+d));n+=2;}return n+" décisions de blocage embarquées";});
        r.check("FILTER-EXCEPTION",()->{FilterIndex i=new FilterIndex(Collections.singleton("example.test"),Collections.singleton("safe.example.test"));require(i.blocked("ads.example.test")&&!i.blocked("sub.safe.example.test")&&!i.blocked("notexample.test"));return "Suffixes et exceptions";});
        r.check("DNS-PARSER",()->{byte[] q=query("example.com",1);require(Dns.question(q).name.equals("example.com")&&Dns.question(new byte[8])==null);byte[] a=answer(q);require(Dns.validResponse(q,a));a[0]^=1;require(!Dns.validResponse(q,a));return "Requête valide, invalide et ID incorrect";});
        for(int ch=0;ch<4;ch++){final int c=ch;r.check("POLICY-"+ch,()->{
            NetworkDiagnostics s=new NetworkDiagnostics();int[] calls={0};Resolver resolver=new Resolver(q->{calls[0]++;return Dns.error(q,Dns.question(q),0);},()->0L);
            for(int type:new int[]{1,28,65}){byte[] q=query("ads.example.test",type);require((DnsPolicy.resolve(q,n->true,resolver,s,c,()->0L)[3]&15)==3);require((DnsPolicy.resolve(q,n->false,resolver,s,c,()->0L)[3]&15)==0);}
            require(calls[0]==3&&s.snapshot().rows[c][0]==6&&s.snapshot().rows[c][1]==3);return "6 décisions simulées et compteurs locaux";});}
        for(int f:new int[]{4,6})r.check("UDP-IP"+f,()->{byte[] q=query("example.com",1),p=packet(f,q);Packet parsed=Packet.parse(p,p.length);require(parsed!=null&&parsed.ipv6==(f==6)&&Arrays.equals(q,parsed.query));byte[] a=parsed.response(answer(q));int h=f==4?20:40;require(Dns.u16(a,h)==53&&Dns.u16(a,h+2)==49152&&Dns.validResponse(q,Arrays.copyOfRange(a,h+8,a.length)));return "Paquet synthétique analysé et réponse générée (sans TUN)";});
        r.check("CACHE-TTL",()->{long[] t={0};DnsCache cache=new DnsCache(2,4096,()->t[0]);byte[] q=query("example.com",1);cache.put(q,answer(q));require(cache.size()==1&&cache.get(q)!=null);t[0]=31000;require(cache.get(q)==null);return "Insertion, lecture et expiration";});
        r.check("TCP-FRAME",()->{byte[] q=query("example.com",1),frame=TcpDnsFraming.encode(q);TcpDnsFraming p=new TcpDnsFraming(65535);int[] n={0};for(int i=0;i<frame.length;i++)p.feed(frame,i,1,x->{require(Arrays.equals(q,x));n[0]++;});require(n[0]==1&&p.atBoundary());return "Trame fragmentée reconstituée";});
        r.check("TCP-FALLBACK",()->{TcpHealth h=new TcpHealth();h.ready(4);h.ready(6);require(h.state()==TcpHealth.State.READY&&h.fail());h.ready(4);require(h.state()==TcpHealth.State.DEGRADED&&!h.running());h.stop();require(h.state()==TcpHealth.State.STOPPED);return "Machine d’états isolée (pas une panne réelle)";});
        int denied=0;for(String d:rules.deny)if(live.test(d))denied++;
        r.add("FILTER-LIVE",Status.INFO,denied+"/"+rules.deny.size()+" domaines embarqués bloqués par l’index courant; exceptions et état du VPN peuvent expliquer les écarts");
    }
    static void network(Report r,Resolver.Upstream upstream,LongSupplier clock,boolean consent){
        if(!consent){r.add("DOH",Status.SKIP,"Test externe non demandé");return;}
        for(int type:new int[]{1,28})r.check("DOH-"+type,()->{byte[] q=query("example.com",type);long t=clock.getAsLong();byte[] a=upstream.resolve(q);require(Dns.validResponse(q,a)&&(a[3]&15)==0&&Dns.u16(a,6)>0);return "example.com, réponse valide, "+(clock.getAsLong()-t)+" ms; hors tunnel";});
    }
}

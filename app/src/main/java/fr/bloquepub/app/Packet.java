package fr.bloquepub.app;
import java.util.Arrays;
/** UDP DNS packets on the two virtual resolver addresses, without IP fragmentation. */
public final class Packet {
    public static final byte[] SERVER={10,(byte)231,0,2};
    public static final byte[] SERVER6={(byte)0xfd,0x42,0x42,0x50,0,0,0,0,0,0,0,0,0,0,0,2};
    public final byte[] source,query; public final int port; public final boolean ipv6;
    private Packet(byte[] s,int p,byte[] q,boolean v){source=s;port=p;query=q;ipv6=v;}
    public static Packet parse(byte[] b,int n){
        if(b==null||n<28||n>b.length)return null;
        int v=(b[0]&255)>>>4,h,total,src,dst;byte[] server;
        if(v==4){h=(b[0]&15)*4;total=Dns.u16(b,2);src=12;dst=16;server=SERVER;
            if(h<20||h+8>n||b[9]!=17||(Dns.u16(b,6)&0x3fff)!=0)return null;
        }else if(v==6){if(n<48)return null;h=40;total=40+Dns.u16(b,4);src=8;dst=24;server=SERVER6;
            if(total!=n)return null;
            int next=b[6]&255, extensions=0;
            // Accept bounded, padding-only option headers. Routing, AH, ESP and
            // non-atomic fragmentation are intentionally not supported.
            while(next!=17){
                if(++extensions>4||h+8>total)return null;
                int following=b[h]&255;
                if(next==44){if(b[h+1]!=0||Dns.u16(b,h+2)!=0)return null;h+=8;}
                else if(next==0||next==60){
                    if(next==0&&h!=40)return null;
                    int end=h+8*((b[h+1]&255)+1);if(end>total)return null;
                    int pos=h+2;while(pos<end){int kind=b[pos++]&255;if(kind==0)continue;if(kind!=1||pos>=end)return null;int size=b[pos++]&255;if(size>end-pos)return null;for(int j=0;j<size;j++)if(b[pos+j]!=0)return null;pos+=size;}h=end;
                }else return null;
                next=following;
            }}
        else return null;
        if(total!=n||total<h+8)return null;
        for(int i=0;i<server.length;i++)if(b[dst+i]!=server[i])return null;
        int len=Dns.u16(b,h+4);if(Dns.u16(b,h)==0||Dns.u16(b,h+2)!=53||len<8||h+len!=total)return null;
        if(v==6&&Dns.u16(b,h+6)==0)return null;
        return new Packet(Arrays.copyOfRange(b,src,src+server.length),Dns.u16(b,h),Arrays.copyOfRange(b,h+8,h+len),v==6);
    }
    public int maxDnsSize(){return ipv6?1452:1472;}
    public byte[] response(byte[] dns){
        if(dns.length>maxDnsSize())throw new IllegalArgumentException("MTU");
        int h=ipv6?40:20,len=8+dns.length;byte[] b=new byte[h+len];int sum=17+len;
        if(ipv6){b[0]=0x60;Dns.put(b,4,len);b[6]=17;b[7]=64;System.arraycopy(SERVER6,0,b,8,16);System.arraycopy(source,0,b,24,16);for(int i=8;i<40;i+=2)sum+=Dns.u16(b,i);}
        else{b[0]=0x45;Dns.put(b,2,b.length);b[8]=64;b[9]=17;System.arraycopy(SERVER,0,b,12,4);System.arraycopy(source,0,b,16,4);Dns.put(b,10,checksum(b,0,20,0));for(int i=12;i<20;i+=2)sum+=Dns.u16(b,i);}
        Dns.put(b,h,53);Dns.put(b,h+2,port);Dns.put(b,h+4,len);System.arraycopy(dns,0,b,h+8,dns.length);
        int c=checksum(b,h,len,sum);Dns.put(b,h+6,c==0?65535:c);return b;
    }
    public static int checksum(byte[] b,int off,int len,int sum){for(int i=0;i<len;i+=2)sum+=((b[off+i]&255)<<8)|(i+1<len?b[off+i+1]&255:0);while((sum>>>16)!=0)sum=(sum&65535)+(sum>>>16);return (~sum)&65535;}
}

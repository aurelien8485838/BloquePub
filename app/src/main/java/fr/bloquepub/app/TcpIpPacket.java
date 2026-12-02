package fr.bloquepub.app;

/** Strict routing gate for the experimental DNS-only TCP stack. No fragments,
 * extension headers or traffic to arbitrary destinations reach the native code. */
public final class TcpIpPacket {
    private TcpIpPacket() {}
    public static int family(byte[] b,int n) {
        if(b==null||n<40||n>b.length||n>1500)return 0;
        int v=(b[0]&255)>>>4, h,src,dst; byte[] server;
        if(v==4){h=(b[0]&15)*4;src=12;dst=16;server=Packet.SERVER;
            if(h!=20||Dns.u16(b,2)!=n||b[9]!=6||(Dns.u16(b,6)&0xbfff)!=0||Packet.checksum(b,0,h,0)!=0)return 0;
        }else if(v==6){h=40;src=8;dst=24;server=Packet.SERVER6;
            if(n<60||40+Dns.u16(b,4)!=n||b[6]!=6)return 0;
        }else return 0;
        if(n<h+20||Dns.u16(b,h)==0||Dns.u16(b,h+2)!=53)return 0;
        int header=((b[h+12]&255)>>>4)*4;if(header<20||h+header>n)return 0;
        int sum=6+n-h;
        for(int i=0;i<server.length;i++){
            if(b[dst+i]!=server[i]||b[src+i]!=(i==server.length-1?(byte)1:server[i]))return 0;
        }
        for(int i=src;i<dst+server.length;i+=2)sum+=Dns.u16(b,i);
        return Packet.checksum(b,h,n-h,sum)==0?v:0;
    }
}

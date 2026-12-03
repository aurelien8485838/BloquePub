package fr.bloquepub.app;
import java.util.*;


/** Small, strict DNS wire parser; only standard single-question requests. */
public final class Dns {
    public static int u16(byte[] b,int p){return ((b[p]&255)<<8)|(b[p+1]&255);}
    public static void put(byte[] b,int p,int v){b[p]=(byte)(v>>8);b[p+1]=(byte)v;}
    public static final class Question {
        public final String name; public final int end;
        Question(String n,int e){name=n;end=e;}
    }
    public static Question question(byte[] b){
        if(b==null||b.length<17||u16(b,4)!=1||(b[2]&0xF8)!=0) return null;
        return parseName(b);
    }
    private static Question parseName(byte[] b){
        if(b==null||b.length<17||u16(b,4)!=1)return null;
        StringBuilder n=new StringBuilder(); int p=12;
        while(p<b.length){int len=b[p++]&255;
            if(len==0){if(p+4>b.length)return null;return new Question(n.toString().toLowerCase(Locale.ROOT),p+4);}
            if(len>63||p+len>b.length||n.length()+len+(n.length()>0?1:0)>253)return null;
            if(n.length()>0)n.append('.');
            for(int i=0;i<len;i++){int c=b[p++]&255;if(c<=32||c>=127||c=='.')return null;n.append((char)c);}
        }return null;
    }
    public static byte[] error(byte[] b,Question q,int code){
        byte[] r=Arrays.copyOf(b,q.end);r[2]=(byte)(0x80|(b[2]&1));r[3]=(byte)(0x80|code);for(int i=6;i<12;i++)r[i]=0;return r;
    }
    public static boolean validResponse(byte[] q,byte[] r){
        return validResponse(q,r,question(q));
    }
    static boolean validResponse(byte[] q,byte[] r,Question a){
        Question b=parseName(r);
        return a!=null&&b!=null&&u16(q,0)==u16(r,0)&&(r[2]&0x80)!=0&&(r[2]&0x78)==0&&a.name.equals(b.name)&&u16(q,a.end-4)==u16(r,b.end-4)&&u16(q,a.end-2)==u16(r,b.end-2);
    }
    /** RFC 6891: without a valid OPT record the UDP payload limit is 512 bytes. */
    public static int udpSize(byte[] q){
        Question a=question(q);if(a==null||u16(q,6)!=0||u16(q,8)!=0||u16(q,10)!=1)return 512;
        int p=a.end;if(p+11>q.length||q[p]!=0||u16(q,p+1)!=41)return 512;
        int len=u16(q,p+9);if(p+11+len!=q.length)return 512;
        return Math.max(512,u16(q,p+3));
    }
    public static byte[] fitUdp(byte[] q,Question a,byte[] response,int mtuLimit){
        if(response.length<=Math.min(mtuLimit,udpSize(q)))return response;
        byte[] r=error(q,a,response[3]&15);r[2]|=2;return r;
    }
    public static boolean blocked(String name,Set<String> deny,Set<String> allow){
        if(suffix(name,allow))return false;return suffix(name,deny);
    }
    private static boolean suffix(String n,Set<String>s){while(true){if(s.contains(n))return true;int i=n.indexOf('.');if(i<0)return false;n=n.substring(i+1);}}
}

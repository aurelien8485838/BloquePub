package fr.bloquepub.app;
import java.util.*;
/** Exact immutable suffix index: sorted packed characters and offsets, no per-rule objects retained. */
final class FilterIndex {
    private final Packed deny,allow;
    FilterIndex(Set<String>d,Set<String>a){allow=new Packed(compact(a,Collections.emptySet()));deny=new Packed(compact(d,allow));}
    private static boolean suffix(String n,Set<String>s){while(true){if(s.contains(n))return true;int i=n.indexOf('.');if(i<0)return false;n=n.substring(i+1);}}
    private static Set<String> compact(Set<String> source,Set<String> exceptions){
        HashSet<String> result=new HashSet<>();
        for(String n:source){if(suffix(n,exceptions))continue;int i=n.indexOf('.');if(i<0||!suffix(n.substring(i+1),source))result.add(n);}return result;
    }
    private static Set<String> compact(Set<String> source,Packed exceptions){
        HashSet<String> result=new HashSet<>();
        for(String n:source){if(exceptions.suffix(n,n.length()))continue;int i=n.indexOf('.');if(i<0||!suffix(n.substring(i+1),source))result.add(n);}return result;
    }
    boolean blocked(String name){if(name==null||name.length()>254)return false;String n=name.toLowerCase(Locale.ROOT);int end=n.length();if(n.endsWith("."))end--;return !allow.suffix(n,end)&&deny.suffix(n,end);}
    int denyCount(){return deny.size();}int allowCount(){return allow.size();}
    long payloadBytes(){return deny.payloadBytes()+allow.payloadBytes();}
    private static final class Packed {
        final byte[] ascii;final char[] wide;final int[] offsets;
        Packed(Set<String> source){String[] sorted=source.toArray(new String[0]);Arrays.sort(sorted);offsets=new int[sorted.length+1];boolean narrow=true;int total=0;
            for(int i=0;i<sorted.length;i++){String s=sorted[i];offsets[i]=total;total=Math.addExact(total,s.length());for(int j=0;j<s.length();j++)if(s.charAt(j)>127)narrow=false;}
            offsets[sorted.length]=total;ascii=narrow?new byte[total]:null;wide=narrow?null:new char[total];int at=0;
            for(String s:sorted)for(int j=0;j<s.length();j++){char c=s.charAt(j);if(narrow)ascii[at++]=(byte)c;else wide[at++]=c;}
        }
        int size(){return offsets.length-1;}
        long payloadBytes(){return 4L*offsets.length+(ascii!=null?ascii.length:2L*wide.length);}
        int compare(String q,int from,int end,int row){int a=offsets[row],len=offsets[row+1]-a,n=Math.min(len,end-from);for(int i=0;i<n;i++){int c=ascii!=null?ascii[a+i]&255:wide[a+i];int diff=c-q.charAt(from+i);if(diff!=0)return diff;}return len-(end-from);}
        boolean contains(String q,int from,int end){int lo=0,hi=size()-1;while(lo<=hi){int mid=(lo+hi)>>>1,c=compare(q,from,end,mid);if(c==0)return true;if(c<0)lo=mid+1;else hi=mid-1;}return false;}
        boolean suffix(String q,int end){for(int from=0;;){if(contains(q,from,end))return true;int dot=q.indexOf('.',from);if(dot<0||dot>=end)return false;from=dot+1;}}
    }
}

package fr.bloquepub.app;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
/** DNS-only subset: hosts, exact suffix rules and explicit exceptions. */
public final class RuleParser {
    public static String domain(String s){
        if(s==null)return null;
        s=s.trim().toLowerCase(Locale.ROOT);if(s.endsWith("."))s=s.substring(0,s.length()-1);
        if(s.length()>253||s.indexOf('.')<1||s.equals("localhost.localdomain"))return null;
        int label=0;for(int i=0;i<s.length();i++){char c=s.charAt(i);if(c=='.'){if(label==0||label>63)return null;label=0;}else{if(!(c>='a'&&c<='z'||c>='0'&&c<='9'||c=='-'||c=='_'))return null;label++;}}
        return label==0||label>63?null:s;
    }
    public static Set<String> parse(InputStream in,boolean exceptions)throws IOException{
        HashSet<String> out=new HashSet<>();try(BufferedReader r=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){String line;while((line=r.readLine())!=null){
            String s=line.trim();if(s.startsWith("!")||s.startsWith("#")||s.isEmpty())continue;
            if(exceptions){if(!s.startsWith("@@||")||!s.endsWith("^"))continue;s=s.substring(4,s.length()-1);}
            else if(s.startsWith("||")&&s.endsWith("^"))s=s.substring(2,s.length()-1);
            else if(s.startsWith("0.0.0.0 ")||s.startsWith("127.0.0.1 ")||s.startsWith("0.0.0.0\t")||s.startsWith("127.0.0.1\t")){String[] fields=s.split("\\s+");if(fields.length<2)continue;s=fields[1];}
            s=domain(s);if(s!=null)out.add(s);if(out.size()>400000)throw new IOException("Trop de règles");
        }}return out;
    }
}

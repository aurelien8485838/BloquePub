package fr.bloquepub.app;
import java.util.*;
/** Immutable, compact suffix sets. Exceptions always win, including over a parent deny. */
final class FilterIndex {
    private final Set<String> deny,allow;
    FilterIndex(Set<String>d,Set<String>a){allow=compact(a,Collections.emptySet());deny=compact(d,allow);}
    private static boolean suffix(String n,Set<String>s){while(true){if(s.contains(n))return true;int i=n.indexOf('.');if(i<0)return false;n=n.substring(i+1);}}
    private static Set<String> compact(Set<String> source,Set<String> exceptions){
        HashSet<String> result=new HashSet<>();
        for(String n:source){if(suffix(n,exceptions))continue;int i=n.indexOf('.');if(i<0||!suffix(n.substring(i+1),source))result.add(n);}
        return Collections.unmodifiableSet(result);
    }
    boolean blocked(String name){
        if(name==null||name.length()>254)return false;
        String n=name.toLowerCase(Locale.ROOT);if(n.endsWith("."))n=n.substring(0,n.length()-1);
        // A DNS label may contain characters outside the rule grammar. Do not let
        // such a prefix bypass an otherwise valid blocked or allowed suffix.
        return !suffix(n,allow)&&suffix(n,deny);
    }
    int denyCount(){return deny.size();}int allowCount(){return allow.size();}
}

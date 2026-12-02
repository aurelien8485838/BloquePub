package fr.bloquepub.app;
import android.content.Context;
import android.util.AtomicFile;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class Rules {
    static final String URL="https://adguardteam.github.io/AdGuardSDNSFilter/Filters/filter.txt";
    static final class Snapshot {
        final Set<String> deny,allow;
        Snapshot(Set<String> d,Set<String> a){deny=Collections.unmodifiableSet(new HashSet<>(d));allow=Collections.unmodifiableSet(new HashSet<>(a));}
        boolean blocked(String name){return Dns.blocked(name,deny,allow);}
    }
    static volatile Snapshot snapshot=new Snapshot(Collections.emptySet(),Collections.emptySet());
    static final int MAX=16*1024*1024;
    static synchronized void load(Context c)throws IOException{
        Set<String> d=RuleParser.parse(c.getAssets().open("domains.txt"),false),a=new HashSet<>();File f=new File(c.getFilesDir(),"rules.txt");
        AtomicFile store=new AtomicFile(f);
        if(f.exists()||new File(f.getPath()+".bak").exists()){try{Set<String> downloaded=RuleParser.parse(store.openRead(),false);Set<String> exceptions=RuleParser.parse(store.openRead(),true);d.addAll(downloaded);a.addAll(exceptions);}catch(IOException ignored){}}
        String user=c.getSharedPreferences("bp",0).getString("exceptions","");for(String s:user.split("[\\s,;]+")){String normalized=RuleParser.domain(s);if(normalized!=null)a.add(normalized);}
        snapshot=new Snapshot(d,a);
    }
    private static final Object REFRESH_LOCK=new Object();
    static void refresh(Context c)throws IOException{ synchronized(REFRESH_LOCK){
        javax.net.ssl.HttpsURLConnection con=Net.get(URL,false);byte[] bytes;try{bytes=Net.read(con.getInputStream(),MAX);}finally{con.disconnect();}
        if(RuleParser.parse(new ByteArrayInputStream(bytes),false).size()<1000)throw new IOException("Liste trop courte");
        RuleParser.parse(new ByteArrayInputStream(bytes),true); // Validate both before replacing the file.
        if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
        synchronized(Rules.class){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();AtomicFile file=new AtomicFile(new File(c.getFilesDir(),"rules.txt"));FileOutputStream o=file.startWrite();try{o.write(bytes);file.finishWrite(o);}catch(IOException e){file.failWrite(o);throw e;}
        load(c);c.getSharedPreferences("bp",0).edit().putLong("filters",System.currentTimeMillis()).apply();}
    }
    }
}

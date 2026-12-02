package fr.bloquepub.app;
import android.content.Context;
import android.util.AtomicFile;
import java.io.*;
import java.util.*;

final class Rules {
    static final String URL="https://adguardteam.github.io/AdGuardSDNSFilter/Filters/filter.txt";
    static final class Snapshot {
        final FilterIndex index;
        Snapshot(Set<String>d,Set<String>a){index=new FilterIndex(d,a);}
        boolean blocked(String name){return index.blocked(name);}
    }
    static volatile Snapshot snapshot=new Snapshot(Collections.emptySet(),Collections.emptySet());
    static final int MAX=RuleParser.MAX_BYTES;
    private static Snapshot build(Context c,RuleParser.Parsed downloaded)throws IOException{
        RuleParser.Parsed builtIn=RuleParser.parseBoth(c.getAssets().open("domains.txt"));
        Set<String>d=new HashSet<>(builtIn.deny),a=new HashSet<>(builtIn.allow);
        if(downloaded!=null){d.addAll(downloaded.deny);a.addAll(downloaded.allow);}
        String user=c.getSharedPreferences("bp",0).getString("exceptions","");
        for(String s:user.split("[\\s,;]+")){String normalized=RuleParser.domain(s);if(normalized!=null)a.add(normalized);}
        return new Snapshot(d,a);
    }
    static synchronized void load(Context c)throws IOException{
        File f=new File(c.getFilesDir(),"rules.txt");AtomicFile store=new AtomicFile(f);
        RuleParser.Parsed downloaded=null;
        if(f.exists()||new File(f.getPath()+".bak").exists()){
            try{downloaded=RuleParser.downloaded(store.openRead());}catch(IOException ignored){
                // Invalid/unreadable persisted filters: use built-in rules and user exceptions.
                c.getSharedPreferences("bp",0).edit().remove("filters").putString("filter_status","Filtres locaux utilisés : liste enregistrée indisponible").apply();
            }
        }
        snapshot=build(c,downloaded);
    }
    private static final Object REFRESH_LOCK=new Object();
    static void refresh(Context c)throws IOException{synchronized(REFRESH_LOCK){
        javax.net.ssl.HttpsURLConnection con=Net.get(URL,false);byte[] bytes;
        try{bytes=Net.read(con.getInputStream(),MAX);}finally{con.disconnect();}
        RuleParser.Parsed parsed=RuleParser.downloaded(new ByteArrayInputStream(bytes));
        if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
        synchronized(Rules.class){
            // Prepare the full replacement before changing the on-disk list or live index.
            Snapshot next=build(c,parsed);
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            AtomicFile file=new AtomicFile(new File(c.getFilesDir(),"rules.txt"));
            FileOutputStream o=file.startWrite();
            try{o.write(bytes);if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();file.finishWrite(o);}
            catch(IOException e){file.failWrite(o);throw e;}
            snapshot=next;
            c.getSharedPreferences("bp",0).edit().putLong("filters",System.currentTimeMillis()).apply();
        }
    }}
}

package fr.bloquepub.app;
import android.content.Context;
import android.util.AtomicFile;
import java.io.*;
import java.util.*;

final class Rules {
    static final String URL="https://adguardteam.github.io/AdGuardSDNSFilter/Filters/filter.txt";
    static final class Snapshot {
        final FilterIndex index;
        final boolean loaded, downloaded;
        Snapshot(Set<String>d,Set<String>a){this(new FilterIndex(d,a));}
        Snapshot(FilterIndex index){this(index,false,false);}
        Snapshot(FilterIndex index,boolean loaded,boolean downloaded){this.index=index;this.loaded=loaded;this.downloaded=downloaded;}
        boolean blocked(String name){return index.blocked(name);}
    }
    static volatile Snapshot snapshot=new Snapshot(Collections.emptySet(),Collections.emptySet());
    private static Snapshot build(Context c,RuleParser.Parsed downloaded)throws IOException{
        RuleParser.Parsed builtIn=RuleParser.parseBoth(c.getAssets().open("domains.txt"));
        String user=c.getSharedPreferences("bp",0).getString("exceptions","");
        return new Snapshot((downloaded==null?builtIn:downloaded).mergeForIndex(builtIn,user),true,downloaded!=null);
    }
    static synchronized void load(Context c)throws IOException{
        File f=new File(c.getFilesDir(),"rules.txt");AtomicFile store=new AtomicFile(f);
        RuleParser.Parsed downloaded=null;
        if(f.exists()||new File(f.getPath()+".bak").exists()){
            try{downloaded=RuleParser.downloaded(store.openRead());}catch(InterruptedIOException cancelled){throw cancelled;}catch(IOException ignored){
                RuleParser.checkInterrupted();
                // Invalid/unreadable persisted filters: use built-in rules and user exceptions.
                c.getSharedPreferences("bp",0).edit().remove("filters").putString("filter_status","Filtres locaux utilisés : liste enregistrée indisponible").apply();
            }
        }
        Snapshot next=build(c,downloaded);
        RuleParser.checkInterrupted();
        snapshot=next;
    }
    private static final Object REFRESH_LOCK=new Object();
    static void refresh(Context c)throws IOException{synchronized(REFRESH_LOCK){
        // A private, bounded staging file replaces the full in-memory download.
        try(RuleStaging staged=new RuleStaging(c.getCacheDir())){
            Net.Budget budget=new Net.Budget(60000);
            javax.net.ssl.HttpsURLConnection con=Net.get(URL,false,budget);
            try{staged.receive(Net.body(con,budget,RuleParser.MAX_BYTES));}finally{con.disconnect();}
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            synchronized(Rules.class){
                // Serialize parsing/build with load(), but never hold this lock during HTTPS.
                RuleParser.Parsed parsed=staged.parse();
                Snapshot next=build(c,parsed);
                if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                AtomicFile file=new AtomicFile(new File(c.getFilesDir(),"rules.txt"));
                FileOutputStream o=file.startWrite();
                try{staged.copyTo(o);if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();file.finishWrite(o);}
                catch(IOException|RuntimeException e){file.failWrite(o);throw e;}
                snapshot=next;
                c.getSharedPreferences("bp",0).edit().putLong("filters",System.currentTimeMillis()).apply();
            }
        }
    }}
}

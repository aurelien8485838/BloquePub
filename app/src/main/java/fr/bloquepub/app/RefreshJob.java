package fr.bloquepub.app;
import android.app.job.*;
import android.content.*;
import java.util.concurrent.*;
public final class RefreshJob extends JobService {
    static final int FILTER=11,APK=12,MANUAL=13;
    private final ExecutorService executor=Executors.newSingleThreadExecutor();
    private final java.util.Map<Integer,Future<?>> running=new java.util.HashMap<>();
    private final android.os.Handler main=new android.os.Handler(android.os.Looper.getMainLooper());
    static void schedule(Context c){JobScheduler j=c.getSystemService(JobScheduler.class);ComponentName n=new ComponentName(c,RefreshJob.class);
        if(j.getPendingJob(FILTER)==null)j.schedule(new JobInfo.Builder(FILTER,n).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(6*3600000L).setPersisted(true).build());
        if(!BuildConfig.EXPERIMENTAL_TCP&&j.getPendingJob(APK)==null)j.schedule(new JobInfo.Builder(APK,n).setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED).setPeriodic(24*3600000L).setPersisted(true).build());
    }
    static void manual(Context c){c.getSystemService(JobScheduler.class).schedule(new JobInfo.Builder(MANUAL,new ComponentName(c,RefreshJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build());}
    @Override public boolean onStartJob(JobParameters p){
        int id=p.getJobId();Future<?> previous=running.remove(id);if(previous!=null)previous.cancel(true);
        final java.util.concurrent.FutureTask<Void> task=new java.util.concurrent.FutureTask<Void>(()->{
            boolean fail=false;
            try{if(id!=APK)Rules.refresh(this);}catch(Exception e){fail=true;}
            if(Thread.currentThread().isInterrupted())return null;
            try{if(id!=FILTER&&!BuildConfig.EXPERIMENTAL_TCP)Updates.check(this);}catch(Exception e){fail=true;}
            if(Thread.currentThread().isInterrupted())return null;
            getSharedPreferences("bp",0).edit().putString("refresh_status",fail?"Vérification partielle ou indisponible":"Vérification terminée").apply();
            if(fail)throw new java.io.IOException("Actualisation incomplète");
            return null;
        }){
            @Override protected void done(){
                // Completion must refer to this exact execution, not a rescheduled job with the same id.
                main.post(()->{if(running.get(id)!=this)return;running.remove(id);if(isCancelled())return;try{get();jobFinished(p,false);}catch(Exception e){jobFinished(p,true);}});
            }
        };
        running.put(id,task);executor.execute(task);return true;
    }
    @Override public boolean onStopJob(JobParameters p){Future<?> f=running.remove(p.getJobId());if(f!=null)f.cancel(true);return true;}
    @Override public void onDestroy(){for(Future<?> f:running.values())f.cancel(true);running.clear();executor.shutdownNow();super.onDestroy();}
}

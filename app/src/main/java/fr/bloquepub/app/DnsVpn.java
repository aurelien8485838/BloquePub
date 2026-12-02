package fr.bloquepub.app;
import android.app.*;
import android.content.*;
import android.net.VpnService;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.*;
import java.io.*;
import java.util.concurrent.*;

public final class DnsVpn extends VpnService {
    static volatile boolean active=false;
    static volatile boolean recovering=false;
    static volatile TcpHealth tcpHealth=new TcpHealth();
    static { tcpHealth.stop(); }
    static volatile NetworkDiagnostics diagnostics=new NetworkDiagnostics();
    private ParcelFileDescriptor tun; private Thread reader; private ThreadPoolExecutor workers, tcpWorkers;
    private volatile long generation;
    private ConnectivityManager connectivity; private ConnectivityManager.NetworkCallback callback;
    private volatile Resolver resolver;
    private int recoveryAttempts;
    private long healthySince;
    private final Runnable watchdog=new Runnable(){public void run(){
        if(stopping||tun==null)return;
        Resolver r=resolver;
        if(r!=null&&r.prolongedOutage()){
            tunnelFailed(generation,"Résolveurs DNS indisponibles");return;
        }
        if(r!=null&&!r.isHealthy())healthySince=SystemClock.elapsedRealtime();
        if(r!=null&&r.isHealthy()&&SystemClock.elapsedRealtime()-healthySince>=60000)recoveryAttempts=0;
        MAIN.postDelayed(this,5000);
    }};
    // All tunnel transitions are serialized on the main looper.
    private void tunnelFailed(long token,String reason){
        if(generation!=token||stopping)return;
        if(VpnService.prepare(this)!=null){stopping=true;recovering=false;closeTunnel();stopSelf();return;}
        closeTunnel();getSharedPreferences("bp",0).edit().putString("vpn_error",reason).apply();
        if(recoveryAttempts++<2){recovering=true;MAIN.postDelayed(recover,1000L*recoveryAttempts);}
        else{stopping=true;recovering=false;stopSelf();}
    }
    private volatile boolean stopping;
    private final Runnable recover=()->{if(!stopping&&tun==null)startTunnel();};
    private void watchNetwork(){
        if(callback!=null)return;
        connectivity=getSystemService(ConnectivityManager.class);
        if(connectivity==null)return;
        callback=new ConnectivityManager.NetworkCallback(){
            private Network current; private int state=-1;
            @Override public void onAvailable(Network n){if(!n.equals(current)){current=n;state=-1;changed();}}
            @Override public void onLost(Network n){if(n.equals(current)){current=null;state=-1;changed();}}
            @Override public void onCapabilitiesChanged(Network n,NetworkCapabilities caps){if(n.equals(current)){int next=(caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)?1:0)|(caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)?2:0);if(state!=next){state=next;changed();}}}
            private void changed(){Resolver r=resolver;if(r!=null)r.networkChanged();}
        };
        try{connectivity.registerDefaultNetworkCallback(callback,MAIN);}catch(RuntimeException e){callback=null;}
    }
    private void unwatchNetwork(){if(callback!=null){try{connectivity.unregisterNetworkCallback(callback);}catch(RuntimeException ignored){}callback=null;}}

    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    static final String RELOAD="fr.bloquepub.RELOAD";
    static final String STOP="fr.bloquepub.STOP";
    @Override public int onStartCommand(Intent intent,int flags,int id){
        if(intent!=null&&STOP.equals(intent.getAction())){stopping=true;MAIN.removeCallbacks(recover);closeTunnel();stopSelf();return START_NOT_STICKY;}
        if(intent!=null){recovering=false;stopping=false;recoveryAttempts=0;MAIN.removeCallbacks(recover);}
        if(tun!=null&&intent!=null&&RELOAD.equals(intent.getAction()))closeTunnel();
        if(tun!=null)return START_STICKY;
        return startTunnel();
    }
    private Notification tunnelNotification(int message){return new Notification.Builder(this,"vpn").setSmallIcon(R.drawable.ic_pepouze_notification).setContentTitle(getString(R.string.app_name)).setContentText(getString(message)).setOngoing(true).setContentIntent(Notifications.main(this)).addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel,getString(R.string.brand_stop),PendingIntent.getService(this,1,new Intent(this,DnsVpn.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT)).build()).build();}
    private void tcpReady(long token,TcpHealth health,int family){
        health.ready(family);MAIN.post(()->{if(generation==token&&active&&health.state()==TcpHealth.State.READY)updateTunnelNotification(R.string.brand_notification);});
    }
    private void degradeTcp(long token,TcpHealth health){
        if(!health.fail())return;
        MAIN.post(()->{if(generation==token&&active){if(tcpWorkers!=null)tcpWorkers.shutdownNow();updateTunnelNotification(R.string.tcp_degraded);}});
    }
    private void updateTunnelNotification(int message){NotificationManager nm=getSystemService(NotificationManager.class);if(nm!=null)nm.notify(1,tunnelNotification(message));}
    private int startTunnel(){
        Notifications.channels(this);
        startForeground(1,tunnelNotification(R.string.tcp_starting));
        try{
            if(VpnService.prepare(this)!=null)throw new IOException("Autorisation VPN nécessaire");
            Builder b=new Builder().setSession(getString(R.string.app_name)).setMtu(1500).setBlocking(true).addAddress("10.231.0.1",32).addDnsServer("10.231.0.2").addRoute("10.231.0.2",32).addAddress("fd42:4250::1",128).addDnsServer("fd42:4250::2").addRoute("fd42:4250::2",128);
            // Own HTTPS requests use the physical network and its DNS, not the tunnel.
            b.addDisallowedApplication(getPackageName());
            for(String pkg:getSharedPreferences("bp",0).getStringSet("excluded_apps",java.util.Collections.emptySet())) {
                if(!pkg.equals(getPackageName()))try{b.addDisallowedApplication(pkg);}catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
            }
            tun=b.establish();if(tun==null)throw new IOException("VPN indisponible");
            final long token=++generation;final ParcelFileDescriptor fd=tun;
            final Resolver localResolver=new Resolver(Net::resolve, SystemClock::elapsedRealtime);resolver=localResolver;watchNetwork();
            workers=new ThreadPoolExecutor(4,4,30,TimeUnit.SECONDS,new ArrayBlockingQueue<>(32));workers.allowCoreThreadTimeOut(true);
            tcpWorkers=new ThreadPoolExecutor(2,2,30,TimeUnit.SECONDS,new ArrayBlockingQueue<>(8));tcpWorkers.allowCoreThreadTimeOut(true);
            final NetworkDiagnostics stats=new NetworkDiagnostics();diagnostics=stats;
            final TcpHealth health=new TcpHealth();tcpHealth=health;
            final ThreadPoolExecutor tcpPool=tcpWorkers;
            ThreadPoolExecutor pool=workers;recovering=false;active=true;getSharedPreferences("bp",0).edit().remove("vpn_error").apply();
            reader=new Thread(()->loop(fd,pool,tcpPool,token,localResolver,stats,health),"bp-tun");reader.start();healthySince=SystemClock.elapsedRealtime();MAIN.removeCallbacks(watchdog);MAIN.postDelayed(watchdog,5000);return START_STICKY;
        }catch(Exception e){closeTunnel();recovering=false;getSharedPreferences("bp",0).edit().putString("vpn_error",e.getClass().getSimpleName()).apply();stopSelf();return START_NOT_STICKY;}
    }
    private void loop(ParcelFileDescriptor fd,ThreadPoolExecutor pool,ThreadPoolExecutor tcpPool,long token,Resolver localResolver,NetworkDiagnostics stats,TcpHealth health){
        TcpVpnWorker tcp4=null,tcp6=null;
        try{
            Rules.load(this);if(generation!=token)return;FileInputStream in=new FileInputStream(fd.getFileDescriptor());FileOutputStream out=new FileOutputStream(fd.getFileDescriptor());byte[] buf=new byte[1501];
            try{
                TcpVpnWorker.Send output=packet->{synchronized(out){if(generation==token&&health.running())out.write(packet);}};
                java.util.function.Consumer<Throwable> failure=e->degradeTcp(token,health);
                tcp4=new TcpVpnWorker(4,MultiTcpTransport.nativeEngine(),tcpPool,q->resolveDns(q,localResolver,stats,NetworkDiagnostics.TCP4),output,()->generation==token&&health.running(),failure,SystemClock::elapsedRealtime,stats,()->tcpReady(token,health,4));
                tcp6=new TcpVpnWorker(6,MultiTcpTransport.nativeEngine(),tcpPool,q->resolveDns(q,localResolver,stats,NetworkDiagnostics.TCP6),output,()->generation==token&&health.running(),failure,SystemClock::elapsedRealtime,stats,()->tcpReady(token,health,6));
            }catch(RuntimeException|LinkageError e){degradeTcp(token,health);}
            while(generation==token&&!Thread.currentThread().isInterrupted()){
                int n=in.read(buf);if(n<0)break;if(n>1500){stats.invalidPacket();continue;}
                int family=TcpIpPacket.family(buf,n);if(family!=0){TcpVpnWorker w=family==4?tcp4:tcp6;if(!health.running()||w==null){stats.dropped(NetworkDiagnostics.channel(true,family));}else w.offer(buf,n);continue;}
                Packet p=Packet.parse(buf,n);if(p==null){stats.invalidPacket();continue;}Dns.Question q=Dns.question(p.query);if(q==null){stats.invalidPacket();continue;}
                final int channel=NetworkDiagnostics.channel(false,p.ipv6?6:4);
                long queued=SystemClock.elapsedRealtime();
                Runnable task=()->{if(generation!=token||Thread.currentThread().isInterrupted())return;byte[] r;try{if(SystemClock.elapsedRealtime()-queued>2000){stats.rejected(channel);throw new IOException("Requête expirée");}r=resolveDns(p.query,localResolver,stats,channel);}catch(Exception e){r=Dns.error(p.query,q,2);}send(out,p,r,q,token);};
                try{pool.execute(task);}catch(RejectedExecutionException e){stats.rejected(channel);send(out,p,Dns.error(p.query,q,2),q,token);}
            }
        }catch(Exception | LinkageError e){if(generation==token)getSharedPreferences("bp",0).edit().putString("vpn_error","Tunnel interrompu").apply();}finally{if(tcp4!=null)tcp4.close();if(tcp6!=null)tcp6.close();MAIN.post(()->tunnelFailed(token,"Tunnel interrompu"));}
    }
    private byte[] resolveDns(byte[] query,Resolver r,NetworkDiagnostics stats,int channel)throws IOException{
        long start=SystemClock.elapsedRealtime();boolean denied=false,failed=true;
        try{
            Dns.Question q=Dns.question(query);if(q==null)throw new IOException("Requête DNS invalide");
            denied=Rules.snapshot.blocked(q.name);
            byte[] response=denied?Dns.error(query,q,3):r.resolve(query);
            failed=response==null||response.length<12||(response[3]&15)==2||(response[3]&15)==5;
            return response;
        }finally{stats.complete(channel,denied,failed,SystemClock.elapsedRealtime()-start);}
    }
    private void send(FileOutputStream out,Packet p,byte[] r,Dns.Question q,long token){
        // Respect the client UDP limit and MTU. TCP is handled locally when available.
        r=Dns.fitUdp(p.query,q,r,p.maxDnsSize());
        synchronized(out){if(generation!=token)return;try{out.write(p.response(r));}catch(IOException e){MAIN.post(()->tunnelFailed(token,"Écriture du tunnel interrompue"));}}
    }
    @Override public void onRevoke(){stopping=true;MAIN.post(()->{MAIN.removeCallbacks(recover);closeTunnel();stopSelf();});super.onRevoke();}
    private void closeTunnel(){MAIN.removeCallbacks(watchdog);generation++;tcpHealth.stop();active=false;resolver=null;if(workers!=null)workers.shutdownNow();if(tcpWorkers!=null)tcpWorkers.shutdownNow();tcpWorkers=null;if(reader!=null)reader.interrupt();if(tun!=null)try{tun.close();}catch(IOException ignored){}tun=null;workers=null;reader=null;}
    @Override public void onDestroy(){recovering=false;stopping=true;MAIN.removeCallbacks(recover);unwatchNetwork();closeTunnel();stopForeground(true);super.onDestroy();}
}

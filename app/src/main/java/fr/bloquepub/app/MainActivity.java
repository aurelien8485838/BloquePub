package fr.bloquepub.app;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import java.text.DateFormat;
import java.util.Date;

public final class MainActivity extends Activity {
    private TextView status,count,details,statusDetail;private ImageView logo,mascot;private Button toggle,install,diagnosticButton;private final Handler h=new Handler(Looper.getMainLooper());private boolean resumed;private long fastUntil;private long lastFilterTime=Long.MIN_VALUE;private String filterLabel;
    private final Runnable tick=new Runnable(){public void run(){if(!resumed)return;render();h.postDelayed(this,UiRefresh.interval(DnsVpn.active,DnsVpn.recovering||DnsVpn.tcpHealth.state()==TcpHealth.State.STARTING||SystemClock.elapsedRealtime()<fastUntil));}};
    private void refreshSoon(){fastUntil=SystemClock.elapsedRealtime()+5000;if(resumed){h.removeCallbacks(tick);h.post(tick);}}
    private static void setIfChanged(TextView v,CharSequence value){if(!android.text.TextUtils.equals(v.getText(),value))v.setText(value);}
    private void setIfChanged(TextView v,int resource){setIfChanged(v,getText(resource));}
    private int dp(int x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    private TextView text(String s,int size){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(getColor(R.color.pepouze_onsurface));
        t.setGravity(Gravity.CENTER);t.setPadding(0,dp(8),0,dp(8));return t;
    }
    private GradientDrawable rounded(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(getColor(color));d.setCornerRadius(dp(radius));return d;
    }
    private LinearLayout card(LinearLayout parent,int color,int radius){
        LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);c.setBackground(rounded(color,radius));
        c.setPadding(dp(16),dp(16),dp(16),dp(16));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(16);parent.addView(c,lp);return c;
    }
    private void bold(TextView v){v.setTypeface(v.getTypeface(),Typeface.BOLD);}
    private Button button(LinearLayout l,String s,Runnable r){return button(l,s,r,0,false);}
    private Button button(LinearLayout l,String s,Runnable r,int icon,boolean primary){
        Button b=new Button(this);b.setText(s);b.setTextSize(16);b.setAllCaps(false);b.setMinHeight(dp(48));
        int foreground=getColor(primary?R.color.pepouze_onprimary:R.color.pepouze_onsurface);
        b.setTextColor(foreground);b.setBackgroundTintList(null);b.setStateListAnimator(null);b.setBackground(new RippleDrawable(ColorStateList.valueOf((foreground&0x00ffffff)|0x20000000),
            rounded(primary?R.color.pepouze_primary:R.color.pepouze_surface,primary?24:16),null));
        b.setPadding(dp(16),dp(12),dp(16),dp(12));
        if(icon!=0){b.setCompoundDrawablesRelativeWithIntrinsicBounds(icon,0,0,0);b.setCompoundDrawablePadding(dp(12));}
        b.setOnClickListener(v->r.run());LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);l.addView(b,lp);return b;
    }
    @Override public void onCreate(Bundle b){super.onCreate(b);Notifications.channels(this);RefreshJob.schedule(this);Context app=getApplicationContext();new Thread(()->Updates.cleanup(app)).start();
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(getColor(R.color.pepouze_background));
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(dp(24),dp(24),dp(24),dp(24));scroll.addView(l);setContentView(scroll);
        logo=new ImageView(this);logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logo.setContentDescription(getString(R.string.app_name));
        LinearLayout.LayoutParams logoParams=new LinearLayout.LayoutParams(-1,dp(64));logoParams.bottomMargin=dp(8);l.addView(logo,logoParams);
        TextView slogan=text(getString(R.string.brand_slogan),16);slogan.setTextColor(getColor(R.color.pepouze_onsurfacevariant));l.addView(slogan);
        l.addView(text(getString(R.string.brand_description),14));
        LinearLayout hero=card(l,R.color.pepouze_primarycontainer,24);
        mascot=new ImageView(this);mascot.setScaleType(ImageView.ScaleType.FIT_CENTER);mascot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(dp(96),dp(96));mp.gravity=Gravity.CENTER_HORIZONTAL;hero.addView(mascot,mp);
        status=text("",24);bold(status);status.setTextColor(getColor(R.color.pepouze_onprimarycontainer));hero.addView(status);
        statusDetail=text("",16);statusDetail.setTextColor(getColor(R.color.pepouze_onprimarycontainer));hero.addView(statusDetail);
        toggle=button(hero,getString(R.string.enable_protection),()->{if(DnsVpn.active||DnsVpn.recovering){stopService(new Intent(this,DnsVpn.class));}else{Intent i=android.net.VpnService.prepare(this);if(i!=null)startActivityForResult(i,10);else startVpn();}refreshSoon();},0,true);
        LinearLayout stats=card(l,R.color.pepouze_surface,24);count=text("",20);bold(count);stats.addView(count);details=text("",14);details.setTextColor(getColor(R.color.pepouze_onsurfacevariant));stats.addView(details);
        TextView heading=text(getString(R.string.brand_settings),24);bold(heading);l.addView(heading);
        button(l,"Actualiser les filtres et vérifier l’APK",()->{RefreshJob.manual(this);refreshSoon();},R.drawable.ic_pepouze_filter,false);
        install=button(l,"Installer la mise à jour",this::installUpdate,R.drawable.ic_pepouze_bell,false);
        button(l,"Exceptions de domaines",this::exceptions,R.drawable.ic_pepouze_shield,false);
        button(l,"Applications à exclure",this::appExceptions,R.drawable.ic_pepouze_apps,false);
        button(l,"Paramètres VPN Android",()->startActivity(new Intent(Settings.ACTION_VPN_SETTINGS)),R.drawable.ic_pepouze_settings,false);
        diagnosticButton=button(l,"Diagnostic réseau (local)",this::diagnostic,R.drawable.ic_pepouze_activity,false);
        button(l,"Centre de tests complet",()->startActivity(new Intent(this,TestCenterActivity.class)),R.drawable.ic_pepouze_activity,false);
        TextView limits=text(getString(R.string.brand_limits),14);limits.setTextColor(getColor(R.color.pepouze_onsurfacevariant));l.addView(limits);
        l.addView(text(getString(R.string.brand_version,BuildConfig.VERSION_NAME),12));
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},11);
        if(!getSharedPreferences("bp",0).getBoolean("initial_refresh",false)&&RefreshJob.manual(this)){getSharedPreferences("bp",0).edit().putBoolean("initial_refresh",true).apply();}
    }
    private void startVpn(){try{startForegroundService(new Intent(this,DnsVpn.class));refreshSoon();}catch(Exception e){Toast.makeText(this,"Démarrage impossible",Toast.LENGTH_LONG).show();}}
    @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==10&&c==RESULT_OK)startVpn();}
    @Override protected void onStart(){super.onStart();logo.setImageResource(R.drawable.pepouze_logo);render();}
    @Override protected void onResume(){super.onResume();resumed=true;refreshSoon();}
    @Override protected void onPause(){resumed=false;h.removeCallbacks(tick);super.onPause();}
    @Override protected void onStop(){logo.setImageDrawable(null);mascot.setImageDrawable(null);mascot.setTag(null);super.onStop();}
    private void render(){
        boolean active=DnsVpn.active,recovering=DnsVpn.recovering;
        android.content.SharedPreferences prefs=getSharedPreferences("bp",0);
        long t=prefs.getLong("filters",0);String error=prefs.getString("vpn_error","");
        TcpHealth.State tcp=DnsVpn.tcpHealth.state();
        boolean degraded=active&&tcp==TcpHealth.State.DEGRADED;
        boolean starting=active&&tcp==TcpHealth.State.STARTING;
        boolean incident=!active&&!recovering&&!error.isEmpty();
        setIfChanged(status,degraded?R.string.tcp_degraded:starting?R.string.tcp_starting:active?R.string.protection_active:recovering?R.string.protection_reconnecting:incident?R.string.error_title:R.string.protection_inactive);
        setIfChanged(statusDetail,degraded?R.string.tcp_degraded_detail:starting?R.string.tcp_starting:active?R.string.brand_active_detail:recovering?R.string.brand_reconnecting_detail:incident?R.string.brand_error_detail:R.string.brand_pause_detail);
        int mascotId=degraded?R.drawable.pepouze_error:starting?R.drawable.pepouze_pause:active?R.drawable.pepouze_happy:incident?R.drawable.pepouze_error:R.drawable.pepouze_pause;
        if(!Integer.valueOf(mascotId).equals(mascot.getTag())){mascot.setImageResource(mascotId);mascot.setTag(mascotId);}
        setIfChanged(toggle,active||recovering?R.string.pause_protection:incident?R.string.retry:R.string.enable_protection);
        setIfChanged(count,getString(R.string.blocked_count,DnsVpn.diagnostics.blocked()));
        if(t!=lastFilterTime){lastFilterTime=t;filterLabel=t==0?getString(R.string.filters_initial):getString(R.string.filters_date,DateFormat.getDateTimeInstance().format(new Date(t)));}
        String refresh=getString(R.string.refresh_report,prefs.getString("refresh_status",""),prefs.getString("filter_status",""),
            prefs.getString("apk_status",""));
        setIfChanged(details,getString(R.string.details_format,filterLabel,refresh,
            getString(R.string.auto_updates),
            error.isEmpty()?"":getString(R.string.details_error_suffix,getString(R.string.vpn_error,error))));
        int visibility=Updates.apk(this).exists()?View.VISIBLE:View.GONE;if(install.getVisibility()!=visibility)install.setVisibility(visibility);
    }
    private void diagnostic(){
        NetworkDiagnostics.Snapshot snap=DnsVpn.diagnostics.snapshot();TcpHealth.State tcp=DnsVpn.tcpHealth.state();diagnosticButton.setEnabled(false);
        new Thread(()->{long measured;try{measured=android.os.Debug.getPss();}catch(RuntimeException e){measured=-1;}
            final long pss=measured;runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){diagnosticButton.setEnabled(true);if(resumed)showDiagnostic(snap,pss,tcp);}});},"bp-diagnostic").start();
    }
    private void showDiagnostic(NetworkDiagnostics.Snapshot snap,long pss,TcpHealth.State tcp){
        String[] names={"UDP IPv4","UDP IPv6","TCP IPv4","TCP IPv6"};
        StringBuilder b=new StringBuilder(getString(R.string.brand_version,BuildConfig.VERSION_NAME)).append("\nMesures du tunnel courant / dernier tunnel, non persistées.\n");
        b.append("État TCP : ").append(tcp).append("\n");
        for(int i=0;i<4;i++){
            long[] r=snap.rows[i];b.append("\n").append(names[i]).append(": ");
            b.append("\nTraitements terminés : ").append(r[0]).append(" | Bloquées : ").append(r[1])
                .append(" | Échecs de résolution : ").append(r[2]).append("\nLatence de traitement moyenne / max (ms) : ")
                .append(r[0]==0?"—":Long.toString(snap.mean(i))).append(" / ").append(r[0]==0?"—":Long.toString(r[4]))
                .append("\nRejets / expiration file : ").append(r[5]).append(" | Événements perdus : ").append(r[6]).append("\n");
        }
        b.append("\nSessions DNS TCP actives IPv4 / IPv6 : ").append(snap.sessions[0]).append(" / ").append(snap.sessions[1]);
        b.append("\nPaquets non pris en charge / invalides : ").append(snap.invalidPackets).append("\n").append(snap.details());
        b.append("\nPSS processus (Kio) : ").append(pss<0?"indisponible":Long.toString(pss));
        b.append("\n\nAucun domaine ni adresse enregistré. Ce diagnostic passif ne génère pas de requête.");
        String report=b.toString();
        new AlertDialog.Builder(this).setTitle(R.string.brand_diagnostic_title).setMessage(report).setPositiveButton("Fermer",null)
            .setNeutralButton("Copier",(d,w)->{android.content.ClipboardManager cm=getSystemService(android.content.ClipboardManager.class);if(cm!=null)cm.setPrimaryClip(ClipData.newPlainText(getString(R.string.brand_diagnostic_clip),report));}).show();
    }
    private void exceptions(){EditText e=new EditText(this);e.setHint("exemple.fr, autre.fr");e.setText(getSharedPreferences("bp",0).getString("exceptions",""));new AlertDialog.Builder(this).setTitle("Domaines à autoriser").setView(e).setNegativeButton("Annuler",null).setPositiveButton("Enregistrer",(d,w)->{getSharedPreferences("bp",0).edit().putString("exceptions",e.getText().toString()).apply();new Thread(()->{try{Rules.load(this);}catch(Exception ignored){}}).start();}).show();}
    private void appExceptions(){
        java.util.TreeMap<String,String> apps=new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Intent launcher=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for(android.content.pm.ResolveInfo a:getPackageManager().queryIntentActivities(launcher,0)){
            String pkg=a.activityInfo.packageName;if(!pkg.equals(getPackageName()))apps.put(a.loadLabel(getPackageManager())+" ("+pkg+")",pkg);
        }
        String[] labels=apps.keySet().toArray(new String[0]),pkgs=apps.values().toArray(new String[0]);
        java.util.Set<String> chosen=new java.util.HashSet<>(getSharedPreferences("bp",0).getStringSet("excluded_apps",java.util.Collections.emptySet()));
        boolean[] checked=new boolean[pkgs.length];for(int i=0;i<pkgs.length;i++)checked[i]=chosen.contains(pkgs[i]);
        new AlertDialog.Builder(this).setTitle("Applications sans filtrage").setMultiChoiceItems(labels,checked,(d,i,on)->{if(on)chosen.add(pkgs[i]);else chosen.remove(pkgs[i]);})
            .setNegativeButton("Annuler",null).setPositiveButton("Appliquer",(d,w)->{getSharedPreferences("bp",0).edit().putStringSet("excluded_apps",chosen).apply();if(DnsVpn.active)startForegroundService(new Intent(this,DnsVpn.class).setAction(DnsVpn.RELOAD));}).show();
    }
    private void installUpdate(){new Thread(()->{boolean ok=Updates.valid(this,Updates.apk(this));runOnUiThread(()->{if(!ok){Toast.makeText(this,"APK invalide ou ancien",Toast.LENGTH_LONG).show();return;}if(!getPackageManager().canRequestPackageInstalls()){startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));Toast.makeText(this,"Autorise cette source, puis réessaie",Toast.LENGTH_LONG).show();return;}try{startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(ApkProvider.URI,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));}catch(Exception e){Toast.makeText(this,"Installateur indisponible",Toast.LENGTH_LONG).show();}});}).start();}
}

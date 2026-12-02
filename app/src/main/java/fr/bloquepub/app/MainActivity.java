package fr.bloquepub.app;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import android.graphics.Color;
import java.text.DateFormat;
import java.util.Date;

public final class MainActivity extends Activity {
    private TextView status,count,details;private Button toggle,install;private final Handler h=new Handler(Looper.getMainLooper());private final Runnable tick=new Runnable(){public void run(){render();h.postDelayed(this,1000);}};
    private int dp(int x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    private TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setGravity(Gravity.CENTER);t.setPadding(0,dp(8),0,dp(8));return t;}
    private Button button(LinearLayout l,String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setOnClickListener(v->r.run());l.addView(b,new LinearLayout.LayoutParams(-1,-2));return b;}
    @Override public void onCreate(Bundle b){super.onCreate(b);Notifications.channels(this);RefreshJob.schedule(this);new Thread(()->Updates.cleanup(this)).start();ScrollView scroll=new ScrollView(this);LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(dp(24),dp(32),dp(24),dp(24));scroll.addView(l);setContentView(scroll);
        l.addView(text(BuildConfig.EXPERIMENTAL_TCP?"BloquePub TCP (test)":"BloquePub",32));l.addView(text(BuildConfig.EXPERIMENTAL_TCP?"Moteur TCP expérimental — ne pas diffuser":"Protection DNS • gratuite et sans root",14));status=text("",24);l.addView(status);toggle=button(l,"Activer",()->{if(DnsVpn.active||DnsVpn.recovering){stopService(new Intent(this,DnsVpn.class));}else{Intent i=android.net.VpnService.prepare(this);if(i!=null)startActivityForResult(i,10);else startVpn();}});
        count=text("",20);l.addView(count);details=text("",14);l.addView(details);
        button(l,BuildConfig.EXPERIMENTAL_TCP?"Actualiser les filtres":"Actualiser les filtres et vérifier l’APK",()->{RefreshJob.manual(this);getSharedPreferences("bp",0).edit().putString("refresh_status","Vérification programmée…").apply();render();});
        install=button(l,"Installer la mise à jour",this::installUpdate);
        button(l,"Exceptions de domaines",this::exceptions);
        button(l,"Applications à exclure",this::appExceptions);
        button(l,"Paramètres VPN Android",()->startActivity(new Intent(Settings.ACTION_VPN_SETTINGS)));
        button(l,"Partager le lien de téléchargement",()->{Intent i=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,"BloquePub : https://github.com/aurelien8485838/BloquePub/releases/latest");startActivity(Intent.createChooser(i,"Partager"));});
        l.addView(text("Un seul VPN à la fois. Certaines publicités et les DNS intégrés aux applications échappent au filtre. Les requêtes DNS autorisées sont transmises à Cloudflare ou Google via HTTPS. Pour un VPN permanent, utilise les paramètres Android sans blocage hors VPN.",14));
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},11);
        if(!getSharedPreferences("bp",0).getBoolean("initial_refresh",false)){RefreshJob.manual(this);getSharedPreferences("bp",0).edit().putBoolean("initial_refresh",true).apply();}
    }
    private void startVpn(){try{startForegroundService(new Intent(this,DnsVpn.class));}catch(Exception e){Toast.makeText(this,"Démarrage impossible",Toast.LENGTH_LONG).show();}}
    @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==10&&c==RESULT_OK)startVpn();}
    @Override protected void onResume(){super.onResume();h.removeCallbacks(tick);h.post(tick);}
    @Override protected void onPause(){h.removeCallbacks(tick);super.onPause();}
    private void render(){
        boolean active=DnsVpn.active;
        status.setText(active?R.string.protection_active:DnsVpn.recovering?R.string.protection_reconnecting:R.string.protection_inactive);
        status.setTextColor(active?0xff66d9a0:Color.LTGRAY);
        toggle.setText(active||DnsVpn.recovering?R.string.deactivate:R.string.activate);
        count.setText(getString(R.string.blocked_count,DnsVpn.blocked.get()));
        android.content.SharedPreferences prefs=getSharedPreferences("bp",0);
        long t=prefs.getLong("filters",0);String error=prefs.getString("vpn_error","");
        String filter=t==0?getString(R.string.filters_initial):getString(R.string.filters_date,DateFormat.getDateTimeInstance().format(new Date(t)));
        details.setText(getString(R.string.details_format,filter,prefs.getString("refresh_status",""),
            getString(BuildConfig.EXPERIMENTAL_TCP?R.string.test_updates_off:R.string.auto_updates),
            error.isEmpty()?"":getString(R.string.details_error_suffix,getString(R.string.vpn_error,error))));
        install.setVisibility(!BuildConfig.EXPERIMENTAL_TCP&&Updates.apk(this).exists()?View.VISIBLE:View.GONE);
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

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
import java.text.DateFormat;
import java.util.Date;

public final class MainActivity extends SecurityDiagnosticActivity {
    private TextView status,count,details,statusDetail,sessionScope,securityStatus,exceptionStatus;private LinearLayout hero;private BrandUi.Section settings;private int heroBackground=-1,heroText=-1;private long lastBlocked=Long.MIN_VALUE;private String lastRefreshStatus,lastFilterStatus,lastApkStatus,lastError;private ImageView logo,mascot;private Button toggle,install,diagnosticButton,appsButton;private final Handler h=new Handler(Looper.getMainLooper());private boolean resumed, checkingInstall;private long fastUntil,appsRequest,installRequest,diagnosticRequest;private long lastFilterTime=Long.MIN_VALUE;private String filterLabel;
    private final Runnable tick=new Runnable(){public void run(){if(!resumed)return;render();h.postDelayed(this,UiRefresh.interval(DnsVpn.active,DnsVpn.recovering||DnsVpn.tcpHealth.state()==TcpHealth.State.STARTING||SystemClock.elapsedRealtime()<fastUntil));}};
    private void refreshSoon(){fastUntil=SystemClock.elapsedRealtime()+5000;if(resumed){h.removeCallbacks(tick);h.post(tick);}}
    private static void setIfChanged(TextView v,CharSequence value){if(!android.text.TextUtils.equals(v.getText(),value))v.setText(value);}
    private void setIfChanged(TextView v,int resource){setIfChanged(v,getText(resource));}
    private int dp(int x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    private TextView text(String s,int size){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(getColor(R.color.pepouze_onsurface));
        t.setGravity(Gravity.CENTER);t.setPadding(0,dp(4),0,dp(4));return t;
    }
    private GradientDrawable rounded(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(getColor(color));d.setCornerRadius(dp(radius));return d;
    }
    private LinearLayout card(LinearLayout parent,int color,int radius){
        LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);c.setBackground(rounded(color,radius));
        c.setPadding(dp(16),dp(16),dp(16),dp(16));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(8);parent.addView(c,lp);return c;
    }
    private void bold(TextView v){v.setTypeface(v.getTypeface(),Typeface.BOLD);}
    private Button button(LinearLayout l,String s,Runnable r){return button(l,s,r,0,false);}
    private Button button(LinearLayout l,String s,Runnable r,int icon,boolean primary){
        return BrandUi.button(l,s,r,icon,primary);
    }
    @Override public void onCreate(Bundle b){super.onCreate(b);if(Build.VERSION.SDK_INT>=33)setRecentsScreenshotEnabled(false);Notifications.channels(this);RefreshJob.schedule(this);Context app=getApplicationContext();new Thread(()->Updates.cleanup(app)).start();
        ScrollView scroll=new ScrollView(this);LinearLayout l=BrandUi.content(scroll);setContentView(scroll);
        logo=new ImageView(this);logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logo.setContentDescription(getString(R.string.app_name));
        LinearLayout.LayoutParams logoParams=new LinearLayout.LayoutParams(-1,dp(44));logoParams.bottomMargin=dp(4);l.addView(logo,logoParams);
        TextView slogan=text(getString(R.string.brand_slogan),16);slogan.setTextColor(getColor(R.color.pepouze_onsurfacevariant));l.addView(slogan);
        hero=card(l,R.color.pepouze_surface,24);
        mascot=new ImageView(this);mascot.setScaleType(ImageView.ScaleType.FIT_CENTER);mascot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(dp(64),dp(64));mp.gravity=Gravity.CENTER_HORIZONTAL;hero.addView(mascot,mp);
        status=text("",24);bold(status);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);status.setTextColor(getColor(R.color.pepouze_onsurface));hero.addView(status);
        statusDetail=text("",16);statusDetail.setTextColor(getColor(R.color.pepouze_onsurface));hero.addView(statusDetail);
        toggle=button(hero,getString(R.string.enable_protection),()->{if(DnsVpn.active||DnsVpn.recovering){stopService(new Intent(this,DnsVpn.class));}else{Intent i=android.net.VpnService.prepare(this);if(i!=null)startActivityForResult(i,10);else startVpn();}refreshSoon();},0,true);
        LinearLayout securityCard=card(l,R.color.pepouze_surface,16);
        TextView securityHeading=text(getString(R.string.ui_security_status),16);bold(securityHeading);securityCard.addView(securityHeading);
        securityStatus=text("",14);securityStatus.setTextColor(getColor(R.color.pepouze_onsurface));
        securityStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);securityCard.addView(securityStatus);
        exceptionStatus=text(getString(R.string.ui_exceptions_unapplied),14);exceptionStatus.setTextColor(getColor(R.color.pepouze_error));
        exceptionStatus.setVisibility(View.GONE);securityCard.addView(exceptionStatus);
        BrandUi.heading(l,R.string.ui_activity);
        LinearLayout stats=card(l,R.color.pepouze_surface,16);
        TextView countLabel=text(getString(R.string.ui_blocked_label),16);stats.addView(countLabel);
        count=text("",32);bold(count);stats.addView(count);
        sessionScope=text("",14);sessionScope.setTextColor(getColor(R.color.pepouze_onsurfacevariant));stats.addView(sessionScope);
        // A pending update must stay discoverable without opening the optional settings.
        install=button(l,getString(R.string.ui_install),this::installUpdate,0,false);
        install.setVisibility(View.GONE);
        settings=new BrandUi.Section(l,R.string.ui_settings,R.drawable.ic_pepouze_settings);
        LinearLayout options=settings.body;
        BrandUi.heading(options,R.string.ui_updates);
        button(options,getString(R.string.ui_refresh),()->{RefreshJob.manual(this);refreshSoon();},R.drawable.ic_pepouze_filter,false);
        details=text("",14);details.setGravity(Gravity.START);details.setTextColor(getColor(R.color.pepouze_onsurfacevariant));options.addView(details);
        BrandUi.heading(options,R.string.ui_filter_settings);
        button(options,getString(R.string.ui_domains),this::exceptions,R.drawable.ic_pepouze_shield,false);
        appsButton=button(options,getString(R.string.ui_apps),this::appExceptions,R.drawable.ic_pepouze_apps,false);
        TextView exclusionHelp=text(getString(R.string.ui_exclusions_help),14);exclusionHelp.setGravity(Gravity.START);options.addView(exclusionHelp);
        button(options,getString(R.string.ui_android_vpn),()->startActivity(new Intent(Settings.ACTION_VPN_SETTINGS)),R.drawable.ic_pepouze_settings,false);
        button(options,getString(R.string.ui_notifications),()->startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName())),R.drawable.ic_pepouze_bell,false);
        BrandUi.heading(options,R.string.ui_diagnostics);
        diagnosticButton=button(options,getString(R.string.ui_diagnostic),this::diagnostic,R.drawable.ic_pepouze_activity,false);
        button(options,getString(R.string.ui_test_center),()->startActivity(new Intent(this,TestCenterActivity.class)),0,false);
        button(options,getString(R.string.ui_device_security),this::deviceSecurity, R.drawable.ic_pepouze_shield,false);
        BrandUi.heading(options,R.string.ui_limits);
        TextView about=text(getString(R.string.brand_description),16);about.setGravity(Gravity.START);options.addView(about);
        TextView limits=text(getString(R.string.brand_limits),14);limits.setGravity(Gravity.START);limits.setTextColor(getColor(R.color.pepouze_onsurfacevariant));options.addView(limits);
        if(b!=null)settings.setExpanded(b.getBoolean("settings_open"));
        l.addView(text(getString(R.string.ui_short_limits),14));
        l.addView(text(getString(R.string.brand_version,BuildConfig.VERSION_NAME),12));
        if(!getSharedPreferences("bp",0).getBoolean("initial_refresh",false)&&RefreshJob.manual(this)){getSharedPreferences("bp",0).edit().putBoolean("initial_refresh",true).apply();}
    }
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putBoolean("settings_open",settings.isExpanded());}
    private void startVpn(){try{startForegroundService(new Intent(this,DnsVpn.class));refreshSoon();}catch(Exception e){Toast.makeText(this,"Démarrage impossible",Toast.LENGTH_LONG).show();return;}maybeAskNotifications();}
    private void maybeAskNotifications(){
        SharedPreferences prefs=getSharedPreferences("bp",0);
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED&&!prefs.getBoolean("notifications_prompted",false)){
            prefs.edit().putBoolean("notifications_prompted",true).apply();
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},11);
        }
    }
    @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==10&&c==RESULT_OK)startVpn();}
    @Override protected void onStart(){super.onStart();logo.setImageResource(R.drawable.pepouze_logo);render();}
    @Override protected void onResume(){super.onResume();resumed=true;refreshSoon();}
    @Override protected void onPause(){resumed=false;appsRequest++;installRequest++;diagnosticRequest++;h.removeCallbacks(tick);super.onPause();}
    @Override protected void onStop(){logo.setImageDrawable(null);mascot.setImageDrawable(null);mascot.setTag(null);super.onStop();}
    private void render(){
        boolean active=DnsVpn.active,recovering=DnsVpn.recovering;
        android.content.SharedPreferences prefs=getSharedPreferences("bp",0);
        long t=prefs.getLong("filters",0);String error=prefs.getString("vpn_error","");
        TcpHealth.State tcp=DnsVpn.tcpHealth.state();
        HomeUiState state=HomeUiState.resolve(active,recovering,tcp,!error.isEmpty(),DnsVpn.dnsOutage);
        // Mint is reserved for a READY tunnel; labels and mascots also identify each state.
        boolean full=state.full();
        int bg=full?R.color.pepouze_primarycontainer:R.color.pepouze_surface;
        int fg=state.warning()?R.color.pepouze_error:full?R.color.pepouze_onprimarycontainer:R.color.pepouze_onsurface;
        if(heroBackground!=bg){hero.setBackground(rounded(bg,24));heroBackground=bg;}
        if(heroText!=fg){status.setTextColor(getColor(fg));statusDetail.setTextColor(getColor(full?R.color.pepouze_onprimarycontainer:R.color.pepouze_onsurface));heroText=fg;}
        int title,description,mascotId;
        switch(state){
            case ACTIVE: title=R.string.protection_active;description=R.string.brand_active_detail;mascotId=R.drawable.pepouze_happy;break;
            case DNS_OUTAGE_UDP_ONLY: title=R.string.dns_outage_udp_only;description=R.string.dns_outage_udp_detail;mascotId=R.drawable.pepouze_error;break;
            case DNS_OUTAGE: title=R.string.dns_outage;description=R.string.dns_outage_detail;mascotId=R.drawable.pepouze_error;break;
            case DEGRADED: title=R.string.tcp_degraded;description=R.string.tcp_degraded_detail;mascotId=R.drawable.pepouze_error;break;
            case INCIDENT: title=R.string.error_title;description=R.string.brand_error_detail;mascotId=R.drawable.pepouze_error;break;
            case STARTING: title=R.string.tcp_starting;description=R.string.ui_starting_detail;mascotId=R.drawable.pepouze_pause;break;
            case RECONNECTING: title=R.string.protection_reconnecting;description=R.string.brand_reconnecting_detail;mascotId=R.drawable.pepouze_pause;break;
            case TRANSITION: title=R.string.ui_transition;description=R.string.ui_transition_detail;mascotId=R.drawable.pepouze_pause;break;
            default: title=R.string.protection_inactive;description=R.string.brand_pause_detail;mascotId=R.drawable.pepouze_pause;break;
        }
        setIfChanged(status,title);setIfChanged(statusDetail,description);
        setIfChanged(securityStatus,Rules.current().homeProtectionText(state.full()));
        int exceptionVisibility=Rules.exceptionsPending()?View.VISIBLE:View.GONE;
        if(exceptionStatus.getVisibility()!=exceptionVisibility)exceptionStatus.setVisibility(exceptionVisibility);
        if(!Integer.valueOf(mascotId).equals(mascot.getTag())){mascot.setImageResource(mascotId);mascot.setTag(mascotId);}
        setIfChanged(toggle,active||recovering?R.string.pause_protection:state==HomeUiState.INCIDENT?R.string.retry:R.string.enable_protection);
        long blocked=DnsVpn.diagnostics.blocked();
        if(blocked!=lastBlocked){setIfChanged(count,getString(R.string.ui_count_value,blocked));lastBlocked=blocked;}
        setIfChanged(sessionScope,active?R.string.ui_current_tunnel:R.string.ui_last_tunnel);
        String refresh=prefs.getString("refresh_status",""),filter=prefs.getString("filter_status",""),apkStatus=prefs.getString("apk_status","");
        boolean dateChanged=t!=lastFilterTime;
        if(dateChanged){lastFilterTime=t;filterLabel=t==0?getString(R.string.filters_initial):getString(R.string.filters_date,DateFormat.getDateTimeInstance().format(new Date(t)));}
        if(dateChanged||!java.util.Objects.equals(lastRefreshStatus,refresh)||!java.util.Objects.equals(lastFilterStatus,filter)||!java.util.Objects.equals(lastApkStatus,apkStatus)||!java.util.Objects.equals(lastError,error)){
            java.util.ArrayList<String> lines=new java.util.ArrayList<>();lines.add(filterLabel);
            for(String value:new String[]{refresh,filter,apkStatus})if(!value.isEmpty())lines.add(value);
            lines.add(getString(R.string.auto_updates));
            if(!error.isEmpty())lines.add(getString(R.string.vpn_error,error));
            setIfChanged(details,android.text.TextUtils.join("\n",lines));
            lastRefreshStatus=refresh;lastFilterStatus=filter;lastApkStatus=apkStatus;lastError=error;
        }
        int visibility=Updates.apk(this).exists()?View.VISIBLE:View.GONE;if(install.getVisibility()!=visibility)install.setVisibility(visibility);
        install.setEnabled(!checkingInstall);setIfChanged(install,checkingInstall?R.string.ui_install_checking:R.string.ui_install);
    }
    private void diagnostic(){
        if(!resumed||!diagnosticButton.isEnabled())return;
        final long request=++diagnosticRequest;
        NetworkDiagnostics.Snapshot snap=DnsVpn.diagnostics.snapshot();TcpHealth.State tcp=DnsVpn.tcpHealth.state();diagnosticButton.setEnabled(false);
        new Thread(()->{long measured;try{measured=android.os.Debug.getPss();}catch(RuntimeException e){measured=-1;}
            final long pss=measured;runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){diagnosticButton.setEnabled(true);if(resumed&&request==diagnosticRequest)showDiagnostic(snap,pss,tcp);}});},"bp-diagnostic").start();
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
            .setNeutralButton("Copier",(d,w)->{PrivacyUi.copySensitive(this,getString(R.string.brand_diagnostic_clip),report);}).show();
    }
    private void exceptions(){
        LinearLayout fields=new LinearLayout(this);fields.setOrientation(LinearLayout.VERTICAL);fields.setPadding(dp(24),dp(8),dp(24),dp(8));
        TextView label=new TextView(this);label.setText(R.string.ui_domain_help);label.setTextSize(16);fields.addView(label);
        EditText e=new EditText(this);e.setId(View.generateViewId());label.setLabelFor(e.getId());e.setTextSize(16);e.setMinHeight(dp(48));
        e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        e.setMaxLines(6);PrivacyUi.privateInput(e);e.setHint(R.string.ui_domain_hint);e.setText(getSharedPreferences("bp",0).getString("exceptions",""));fields.addView(e);
        // Reject an oversized edit instead of silently truncating a pasted domain.
        e.setFilters(new android.text.InputFilter[]{(source,start,end,dest,dstart,dend)->{
            if(ExceptionInput.acceptsEdit(dest.length(),dend-dstart,end-start))return null;
            e.setError(getString(R.string.ui_domain_limit));return dest.subSequence(dstart,dend);
        }});
        ScrollView scroll=new ScrollView(this);scroll.addView(fields);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(R.string.ui_domains).setView(scroll).setNegativeButton("Annuler",null).setPositiveButton("Enregistrer",null).create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String raw=e.getText().toString();
            ExceptionInput.Result validation=ExceptionInput.validate(raw);
            if(validation!=ExceptionInput.Result.OK){e.setError(getString(validation==ExceptionInput.Result.TOO_LARGE?R.string.ui_domain_limit:R.string.ui_domain_invalid));e.requestFocus();return;}
            Context app=getApplicationContext();Object edit=Rules.saveExceptions(app,raw);dialog.dismiss();refreshSoon();
            new Thread(()->{boolean success;try{Rules.load(app);success=true;}catch(Exception ignored){success=false;}
                final boolean applied=success;runOnUiThread(()->{if(resumed&&!isFinishing()&&!isDestroyed()&&Rules.isCurrentExceptionEdit(edit))Toast.makeText(this,applied&&!Rules.exceptionsPending()?R.string.ui_exceptions_saved:R.string.ui_exceptions_pending,Toast.LENGTH_LONG).show();});},"bp-exceptions").start();
        });
    }
    private void appExceptions(){
        if(!appsButton.isEnabled())return;
        appsButton.setEnabled(false);appsButton.setText(R.string.ui_apps_loading);
        final long request=++appsRequest;
        Context app=getApplicationContext();
        new Thread(()->{
            AppExclusionList result=null;
            try{
                PackageManager pm=app.getPackageManager();
                java.util.Map<String,String> byPackage=new java.util.HashMap<>();
                Intent launcher=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
                for(android.content.pm.ResolveInfo a:pm.queryIntentActivities(launcher,0)){
                    if(a.activityInfo==null)continue;
                    String pkg=a.activityInfo.packageName;
                    if(!pkg.equals(app.getPackageName())&&!byPackage.containsKey(pkg))byPackage.put(pkg,a.loadLabel(pm).toString());
                }
                java.util.Set<String> chosen=app.getSharedPreferences("bp",0).getStringSet("excluded_apps",java.util.Collections.emptySet());
                result=AppExclusionList.build(byPackage,chosen,app.getPackageName(),app.getString(R.string.ui_apps_not_visible));
            }catch(RuntimeException ignored){}
            final AppExclusionList choices=result;
            runOnUiThread(()->{
                if(isFinishing()||isDestroyed())return;
                appsButton.setEnabled(true);appsButton.setText(R.string.ui_apps);
                if(!resumed)return;
                if(request!=appsRequest||!settings.isExpanded())return;
                if(choices==null){Toast.makeText(this,R.string.ui_apps_failed,Toast.LENGTH_LONG).show();return;}
                showAppExceptions(choices);
            });
        },"bp-app-exceptions").start();
    }
    private void showAppExceptions(AppExclusionList choices){
        String[] labels=choices.labels,pkgs=choices.packages;
        java.util.Set<String> chosen=choices.selected;
        boolean[] checked=new boolean[pkgs.length];for(int i=0;i<pkgs.length;i++)checked[i]=chosen.contains(pkgs[i]);
        new AlertDialog.Builder(this).setTitle("Applications sans filtrage").setMultiChoiceItems(labels,checked,(d,i,on)->{if(on)chosen.add(pkgs[i]);else chosen.remove(pkgs[i]);})
            .setNegativeButton("Annuler",null).setPositiveButton("Appliquer",(d,w)->{getSharedPreferences("bp",0).edit().putStringSet("excluded_apps",chosen).apply();if(DnsVpn.active)try{startForegroundService(new Intent(this,DnsVpn.class).setAction(DnsVpn.RELOAD));}catch(RuntimeException e){Toast.makeText(this,R.string.ui_apps_reload_failed,Toast.LENGTH_LONG).show();}}).show();
    }
    private void installUpdate(){
        if(checkingInstall)return;
        checkingInstall=true;install.setEnabled(false);setIfChanged(install,R.string.ui_install_checking);
        final long request=++installRequest;
        Context app=getApplicationContext();
        new Thread(()->{
            boolean ok=Updates.ready(app);
            runOnUiThread(()->{
                checkingInstall=false;
                if(isFinishing()||isDestroyed())return;
                install.setEnabled(true);setIfChanged(install,R.string.ui_install);
                if(!resumed)return;
                if(request!=installRequest)return;
                if(!ok){Toast.makeText(this,"APK invalide ou ancien",Toast.LENGTH_LONG).show();return;}
                try{
                    if(!getPackageManager().canRequestPackageInstalls()){
                        new AlertDialog.Builder(this).setTitle(R.string.ui_install_permission_title)
                            .setMessage(R.string.ui_install_authorize).setNegativeButton("Annuler",null)
                            .setPositiveButton(R.string.ui_install_open_settings,(d,w)->{
                                try{startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));}
                                catch(android.content.ActivityNotFoundException|SecurityException e){Toast.makeText(this,R.string.ui_install_settings_failed,Toast.LENGTH_LONG).show();}
                            }).show();
                        return;
                    }
                    startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(ApkProvider.URI,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
                }catch(RuntimeException e){Toast.makeText(this,"Installateur indisponible",Toast.LENGTH_LONG).show();}
            });
        },"bp-install-check").start();
    }
}

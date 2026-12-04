package fr.bloquepub.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.net.*;
import android.os.*;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** User-triggered test center. No background collection, no automatic upload. */
public final class TestCenterActivity extends Activity {
    private static final int EXPORT=41;
    private static final ReportIo REPORT_IO=new ReportIo();
    private static final java.util.concurrent.atomic.AtomicBoolean REPORT_PREPARATION=new java.util.concurrent.atomic.AtomicBoolean();
    private static final String[] MANUAL={"Navigation Wi-Fi", "Navigation données mobiles", "UDP IPv4 via application externe", "UDP IPv6 via application externe", "TCP IPv4 via application externe", "TCP IPv6 via application externe", "Exceptions de domaines", "Exclusion d’applications", "Bascule Wi-Fi / mobile", "Mode avion puis reprise", "Veille 30 min", "Redémarrage du téléphone", "Actualisation des filtres", "Comparaison publicités sans / avec VPN", "Endurance 24 h et batterie", "Repli UDP après panne TCP réelle", "Installation / mise à jour avec signature compatible"};
    private static final String[] CHOICES={"Non testé", "Réussi (déclaré)", "Échec (déclaré)", "Non applicable"};
    private final Spinner[] manual=new Spinner[MANUAL.length];
    private TextView result,probeStatus,enduranceStatus;
    private EnduranceProbe endurance(){return ((PepouzeApp)getApplication()).enduranceProbe();}
    private MemoryProbe probe(){return ((PepouzeApp)getApplication()).memoryProbe();}
    private Button run,share,save,cancel,copy;
    private CheckBox network;
    private EditText notes;
    private volatile Thread worker;
    private String automatic="Aucune campagne automatique exécutée.\n", pendingExport;
    private NetworkDiagnostics startStats;
    private NetworkDiagnostics.Snapshot startSnapshot;
    private long startAt;
    private int startBattery=-1;
    private boolean running, preparingReport, resumed;
    private long reportGeneration;
    private BrandUi.Section memorySection,enduranceSection,manualSection;
    // Retain sensitive draft text only in process memory across configuration changes.
    private static final class Draft {
        final String automatic, pending, notes;
        Draft(String automatic,String pending,String notes){this.automatic=automatic;this.pending=pending;this.notes=notes;}
    }
    private String completedOrInterrupted(){return running?"Campagne interrompue par recréation de l’écran; relancer.\n":automatic;}
    @Override public Object onRetainNonConfigurationInstance(){return new Draft(completedOrInterrupted(),pendingExport,notes.getText().toString());}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(LinearLayout parent,String value,int size){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(getColor(R.color.pepouze_onsurface));t.setPadding(0,dp(4),0,dp(4));parent.addView(t);return t;}
    private Button button(LinearLayout parent,String label,Runnable task){return BrandUi.button(parent,label,task,0,false);}
    private Button primary(LinearLayout parent,String label,Runnable task){return BrandUi.button(parent,label,task,0,true);}
    @Override public void onCreate(Bundle state){super.onCreate(state);if(Build.VERSION.SDK_INT>=33)setRecentsScreenshotEnabled(false);setTitle("Pépouze — Centre de tests");
        ScrollView scroll=new ScrollView(this);LinearLayout l=BrandUi.content(scroll);setContentView(scroll);
        button(l,getString(R.string.ui_back),this::finish);
        BrandUi.heading(l,R.string.ui_test_center).setTextSize(24);text(l,"Tests internes, tests réseau facultatifs et recette sur téléphone. Aucun rapport envoyé automatiquement. Les tests internes ne prouvent pas le passage dans le tunnel VPN.",16);
        BrandUi.heading(l,R.string.ui_automatic_tests);
        network=new CheckBox(this);network.setMinHeight(dp(48));network.setText(R.string.test_network_consent);l.addView(network);
        run=primary(l,getString(R.string.ui_run_tests),this::start);
        cancel=button(l,"Annuler la campagne",()->{Thread t=worker;if(t!=null)t.interrupt();cancel.setEnabled(false);});cancel.setEnabled(false);cancel.setVisibility(View.GONE);
        result=text(l,automatic,14);result.setTextIsSelectable(true);result.setSaveEnabled(false);
        memorySection=new BrandUi.Section(l,R.string.ui_memory_section,0);
        LinearLayout memory=memorySection.body;
        text(memory,getString(R.string.memory_probe_help),14);
        probeStatus=text(memory,probe().status(),14);
        button(memory,getString(R.string.memory_probe_start),()->{if(running)return;probe().arm();probeStatus.setText(probe().status());});
        button(memory,getString(R.string.memory_probe_status),()->probeStatus.setText(probe().status()));
        enduranceSection=new BrandUi.Section(l,R.string.endurance_title,0);
        LinearLayout enduranceBody=enduranceSection.body;
        text(enduranceBody,getString(R.string.endurance_help),14);
        endurance().load();enduranceStatus=text(enduranceBody,endurance().status(),14);
        button(enduranceBody,getString(R.string.endurance_30),()->confirmStartEndurance(30));
        button(enduranceBody,getString(R.string.endurance_120),()->confirmStartEndurance(120));
        button(enduranceBody,getString(R.string.endurance_1440),()->confirmStartEndurance(1440));
        button(enduranceBody,getString(R.string.endurance_stop),()->{endurance().stop();enduranceStatus.setText(endurance().status());});
        button(enduranceBody,getString(R.string.memory_probe_status),()->enduranceStatus.setText(endurance().status()));
        button(enduranceBody,getString(R.string.endurance_clear),this::confirmClearEndurance);
        manualSection=new BrandUi.Section(l,R.string.ui_manual_tests,0);
        LinearLayout manualBody=manualSection.body;
        text(manualBody,"Les sockets de Pépouze ne traversent pas son VPN. Pour tester le tunnel, utilisez une autre application non exclue (par exemple Termux avec dnsutils). Ne désactivez pas une protection indispensable pour effectuer un test.",14);
        text(manualBody,"Dans Termux, VPN actif :\n dig +notcp +time=5 +tries=1 @10.231.0.2 example.com A\n dig +tcp +time=5 +tries=1 @10.231.0.2 example.com A\n dig -6 +notcp +time=5 +tries=1 @fd42:4250::2 example.com AAAA\n dig -6 +tcp +time=5 +tries=1 @fd42:4250::2 example.com AAAA\n Répétez avec doubleclick.net : NXDOMAIN attendu si bloqué par les règles courantes. Vérifiez les compteurs correspondants. Une exception peut modifier le résultat.",14);
        for(int i=0;i<MANUAL.length;i++){TextView label=text(manualBody,MANUAL[i],16);Spinner s=new Spinner(this,Spinner.MODE_DIALOG);s.setPrompt(MANUAL[i]);s.setId(View.generateViewId());s.setSaveEnabled(false);s.setMinimumHeight(dp(48));label.setLabelFor(s.getId());ArrayAdapter<String> a=choiceAdapter();a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);manualBody.addView(s);manual[i]=s;}
        BrandUi.heading(l,R.string.ui_export);
        TextView notesLabel=text(l,getString(R.string.ui_notes),16);
        notes=new EditText(this);notes.setId(View.generateViewId());notesLabel.setLabelFor(notes.getId());notes.setHint("Observations facultatives (sans adresse IP, identifiant ni donnée personnelle)");notes.setTextSize(16);notes.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);notes.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(4000)});notes.setMinLines(3);PrivacyUi.privateInput(notes);l.addView(notes);
        text(l,"Le rapport inclut le modèle, les dates, les compteurs et vos observations. Vérifiez son contenu avant export : le destinataire ou fournisseur de fichiers choisi peut le conserver. Les brouillons non exportés sont conservés en mémoire uniquement et peuvent être perdus si Android arrête le processus.",14);
        copy=button(l,"Copier le rapport complet",()->prepareReport(0));
        share=button(l,"Partager le rapport texte",()->prepareReport(1));
        save=button(l,"Enregistrer le rapport (.txt)",()->prepareReport(2));
        if(state!=null){memorySection.setExpanded(state.getBoolean("memory_open"));enduranceSection.setExpanded(state.getBoolean("endurance_open"));manualSection.setExpanded(state.getBoolean("manual_open"));network.setChecked(state.getBoolean("network"));int[] values=state.getIntArray("manual");if(values!=null)for(int i=0;i<Math.min(values.length,manual.length);i++)if(values[i]>=0&&values[i]<CHOICES.length)manual[i].setSelection(values[i]);}
        Object retained=getLastNonConfigurationInstance();if(retained instanceof Draft){Draft draft=(Draft)retained;automatic=draft.automatic;pendingExport=draft.pending;notes.setText(draft.notes);result.setText(automatic);}
        updateReportButtons();
        captureBaseline();
    }
    private ArrayAdapter<String> choiceAdapter(){
        return new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,CHOICES){
            private View wrap(View row){
                if(row instanceof TextView){TextView t=(TextView)row;t.setSingleLine(false);t.setMaxLines(Integer.MAX_VALUE);t.setTextSize(16);t.setMinimumHeight(dp(48));}
                return row;
            }
            @Override public View getView(int position,View convertView,ViewGroup parent){return wrap(super.getView(position,convertView,parent));}
            @Override public View getDropDownView(int position,View convertView,ViewGroup parent){return wrap(super.getDropDownView(position,convertView,parent));}
        };
    }
    private void confirmStartEndurance(int minutes){
        if(running||endurance().isBusy()){Toast.makeText(this,R.string.endurance_busy,Toast.LENGTH_SHORT).show();return;}
        if(endurance().hasReport())new AlertDialog.Builder(this).setTitle(R.string.ui_replace_report).setMessage(R.string.ui_replace_report_detail).setNegativeButton("Annuler",null).setPositiveButton("Démarrer",(d,w)->startEndurance(minutes)).show();
        else startEndurance(minutes);
    }
    private void confirmClearEndurance(){if(endurance().isBusy()){Toast.makeText(this,R.string.endurance_busy,Toast.LENGTH_SHORT).show();return;}new AlertDialog.Builder(this).setTitle(R.string.ui_clear_report).setMessage(R.string.ui_clear_report_detail).setNegativeButton("Annuler",null).setPositiveButton("Effacer",(d,w)->{if(endurance().isBusy()){Toast.makeText(this,R.string.endurance_busy,Toast.LENGTH_SHORT).show();return;}endurance().clear();enduranceStatus.setText(endurance().status());}).show();}
    private void startEndurance(int minutes){if(running||!endurance().start(minutes)){Toast.makeText(this,R.string.endurance_busy,Toast.LENGTH_SHORT).show();return;}enduranceStatus.setText(endurance().status());}
    private void captureBaseline(){startStats=DnsVpn.diagnostics;startSnapshot=startStats.snapshot();startAt=SystemClock.elapsedRealtime();startBattery=battery();}
    private int battery(){return battery(this);}
    private static int battery(Context context){BatteryManager b=context.getSystemService(BatteryManager.class);int v=b==null?-1:b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);return v>=0&&v<=100?v:-1;}
    private static String connectivity(Context context){try{ConnectivityManager c=context.getSystemService(ConnectivityManager.class);Network n=c==null?null:c.getActiveNetwork();NetworkCapabilities x=n==null?null:c.getNetworkCapabilities(n);if(x==null)return "indisponible";return "Wi-Fi="+x.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)+", mobile="+x.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)+", VPN="+x.hasTransport(NetworkCapabilities.TRANSPORT_VPN)+", validé="+x.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)+", DNS privé actif="+privateDns(c,n);}catch(RuntimeException e){return "indisponible";}}
    private static String privateDns(ConnectivityManager c,Network n){if(Build.VERSION.SDK_INT<28)return "non applicable";LinkProperties p=c.getLinkProperties(n);return p==null?"inconnu":Boolean.toString(p.isPrivateDnsActive());}
    private void setRunning(boolean b){running=b;run.setEnabled(!b);cancel.setEnabled(b);cancel.setVisibility(b?View.VISIBLE:View.GONE);network.setEnabled(!b);updateReportButtons();}
    private void start(){if(running||preparingReport)return;probe().cancelUnfinished();probeStatus.setText(probe().status());captureBaseline();setRunning(true);automatic="Campagne en cours (résultat non définitif).\n";result.setText(automatic);run.setText(R.string.ui_tests_running);boolean consent=network.isChecked();
        worker=new Thread(()->{
            SelfTest.Report r=new SelfTest.Report();long t=SystemClock.elapsedRealtime(),cpu=Debug.threadCpuTimeNanos();long pss=Debug.getPss();
            try{RuleParser.Parsed p=RuleParser.parseBoth(getAssets().open("domains.txt"));Rules.Snapshot live=Rules.snapshot;SelfTest.offline(r,p,live::blocked);}catch(Exception|LinkageError|AssertionError e){r.add("LOCAL-SUITE",SelfTest.Status.FAIL,e.getClass().getSimpleName());}
            for(int family:new int[]{4,6})for(boolean pipeline:new boolean[]{false,true})r.check("JNI-IP"+family+(pipeline?"-PIPELINE":"-MULTI"),()->{NativeSelfTest.family(family,pipeline);return (pipeline?16:8)+" échanges natifs synthétiques sur cet appareil";});
            SelfTest.benchmarks(r);
            SelfTest.network(r,Net::resolve,SystemClock::elapsedRealtime,consent);
            boolean cancelled=Thread.currentThread().isInterrupted();
            String output=r.text()+"Durée campagne ms : "+(SystemClock.elapsedRealtime()-t)+"\nCPU thread ms : "+(Debug.threadCpuTimeNanos()-cpu)/1000000+"\nPSS avant/après Kio : "+pss+" / "+Debug.getPss()+"\nCampagne annulée : "+cancelled+"\n";
            runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){automatic=output;result.setText(output);setRunning(false);run.setText(R.string.ui_run_tests);worker=null;}});
        },"pepouze-self-test");worker.start();
    }
    private static String memoryDetails(){Debug.MemoryInfo m=new Debug.MemoryInfo();Debug.getMemoryInfo(m);StringBuilder b=new StringBuilder("Mémoire Android (Kio, catégories non nécessairement additives):");for(String key:new String[]{"summary.java-heap","summary.native-heap","summary.code","summary.stack","summary.graphics","summary.private-other","summary.system","summary.total-pss","summary.total-swap"})b.append("\n").append(key).append(": ").append(m.getMemoryStat(key));return b.toString();}
    private void updateReportButtons(){boolean enabled=!running&&!preparingReport&&pendingExport==null;copy.setEnabled(enabled);save.setEnabled(enabled);share.setEnabled(enabled);}
    private void prepareReport(int action){
        if(!resumed||running||preparingReport||pendingExport!=null)return;
        if(action==2&&REPORT_IO.busy()){Toast.makeText(this,"Enregistrement déjà en cours",Toast.LENGTH_SHORT).show();return;}
        // Views and MemoryProbe belong to the main thread. Capture immutable values before dispatch.
        StringBuilder manualText=new StringBuilder();
        for(int i=0;i<MANUAL.length;i++)manualText.append(MANUAL[i]).append(" : ").append(CHOICES[manual[i].getSelectedItemPosition()]).append('\n');
        final String manualReport=manualText.toString(), observations=notes.getText().toString(), campaign=automatic, memoryReport=probe().report();
        final NetworkDiagnostics baselineStats=startStats;
        final NetworkDiagnostics.Snapshot baselineSnapshot=startSnapshot;
        final long baselineAt=startAt;
        final int baselineBattery=startBattery;
        final Context app=getApplicationContext();
        final long token=++reportGeneration;
        if(!REPORT_PREPARATION.compareAndSet(false,true)){Toast.makeText(this,"Préparation déjà en cours",Toast.LENGTH_SHORT).show();return;}
        preparingReport=true;updateReportButtons();run.setEnabled(false);
        try{new Thread(()->{
            String value=null;
            try{value=report(app,campaign,memoryReport,manualReport,observations,baselineStats,baselineSnapshot,baselineAt,baselineBattery);}catch(RuntimeException ignored){}finally{REPORT_PREPARATION.set(false);}
            final String output=value;
            runOnUiThread(()->{
                if(isFinishing()||isDestroyed())return;
                preparingReport=false;updateReportButtons();run.setEnabled(!running);
                if(!resumed||token!=reportGeneration)return;
                if(output==null){Toast.makeText(this,"Préparation du rapport impossible",Toast.LENGTH_LONG).show();return;}
                deliverReport(action,output);
            });
        },"bp-report-prepare").start();}catch(RuntimeException e){REPORT_PREPARATION.set(false);preparingReport=false;updateReportButtons();run.setEnabled(!running);Toast.makeText(this,"Préparation du rapport impossible",Toast.LENGTH_LONG).show();}
    }
    private void deliverReport(int action,String output){
        try{
            if(action==0){if(PrivacyUi.copySensitive(this,"Rapport Pépouze",output)&&Build.VERSION.SDK_INT<33)Toast.makeText(this,"Rapport copié",Toast.LENGTH_SHORT).show();}
            else if(action==1){Intent i=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,output).putExtra(Intent.EXTRA_SUBJECT,"Rapport Pépouze");startActivity(Intent.createChooser(i,"Partager le rapport"));}
            else{pendingExport=output;updateReportButtons();Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain").putExtra(Intent.EXTRA_TITLE,"Pepouze-rapport-"+BuildConfig.VERSION_NAME+".txt");startActivityForResult(i,EXPORT);}
        }catch(RuntimeException e){pendingExport=null;updateReportButtons();Toast.makeText(this,"Export indisponible",Toast.LENGTH_LONG).show();}
    }
    private static String report(Context app,String automatic,String memoryReport,String manualReport,String observations,NetworkDiagnostics startStats,NetworkDiagnostics.Snapshot startSnapshot,long startAt,int startBattery){StringBuilder b=new StringBuilder("PEPOUZE TEST REPORT v2\n");SimpleDateFormat fmt=new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'",Locale.ROOT);fmt.setTimeZone(TimeZone.getTimeZone("UTC"));b.append("UTC: ").append(fmt.format(new Date())).append("\nVersion: ").append(BuildConfig.VERSION_NAME).append(" / ").append(BuildConfig.VERSION_CODE).append("\nAndroid API: ").append(Build.VERSION.SDK_INT).append("\nModèle: ").append(Build.MODEL).append("\nABI: ").append(Arrays.toString(Build.SUPPORTED_ABIS)).append("\nVPN actif: ").append(DnsVpn.active).append(" | reprise: ").append(DnsVpn.recovering).append(" | TCP: ").append(DnsVpn.tcpHealth.state()).append("\nRéseau vu par Pépouze (hors tunnel): ").append(connectivity(app)).append("\n");
        Rules.Snapshot rules=Rules.snapshot;b.append("Index courant blocages/exceptions: ").append(rules.index.denyCount()).append(" / ").append(rules.index.allowCount()).append("\nIndex tableaux utiles octets: ").append(rules.index.payloadBytes()).append("\nDernière actualisation filtres (epoch ms): ").append(app.getSharedPreferences("bp",0).getLong("filters",0)).append("\n");
        b.append("\n").append(automatic).append("\nCOMPTEURS RÉELS (passifs, cumulés depuis le dernier tunnel)\n");NetworkDiagnostics d=DnsVpn.diagnostics;NetworkDiagnostics.Snapshot end=d.snapshot();boolean same=d==startStats;
        b.append("Même instance de tunnel depuis le début de l’observation: ").append(same).append("\nDurée observation ms: ").append(SystemClock.elapsedRealtime()-startAt).append("\nBatterie début/fin (%): ").append(startBattery).append(" / ").append(battery(app)).append(" (non attribuable à Pépouze seul)\nPSS actuel Kio: ").append(Debug.getPss()).append("\n").append(memoryDetails()).append("\n").append(end.details()).append("\n");
        String[] channels={"UDP4","UDP6","TCP4","TCP6"};for(int i=0;i<4;i++){long[] x=end.rows[i];b.append(channels[i]).append(" total=").append(x[0]).append(" bloquées=").append(x[1]).append(" échecs=").append(x[2]).append(" moyenne_ms=").append(x[0]==0?"N/A":end.mean(i)).append(" max_ms=").append(x[4]).append(" rejets=").append(x[5]).append(" pertes=").append(x[6]);if(same)b.append(" delta_total=").append(x[0]-startSnapshot.rows[i][0]).append(" delta_blocages=").append(x[1]-startSnapshot.rows[i][1]);b.append('\n');}
        b.append("\n").append(memoryReport).append("\n").append(((PepouzeApp)app).enduranceProbe().report()).append("\n");
        b.append("Sessions TCP v4/v6: ").append(Arrays.toString(end.sessions)).append("\nPaquets invalides/non pris en charge: ").append(end.invalidPackets).append("\n\nRECETTE MANUELLE (déclarations utilisateur, non vérifiées automatiquement)\n");b.append(manualReport);b.append("Observations : ").append(observations).append("\n\nLIMITES : les tests internes ne traversent pas le TUN; les compteurs passifs ne prouvent pas à eux seuls un échange précis. Aucun taux de blocage réel ni garantie 100 %. Pas de journal de navigation.\n");return b.toString();}
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putBoolean("network",network.isChecked());out.putBoolean("memory_open",memorySection.isExpanded());out.putBoolean("endurance_open",enduranceSection.isExpanded());out.putBoolean("manual_open",manualSection.isExpanded());int[] a=new int[manual.length];for(int i=0;i<a.length;i++)a[i]=manual[i].getSelectedItemPosition();out.putIntArray("manual",a);}
    @Override protected void onActivityResult(int request,int code,Intent data){
        super.onActivityResult(request,code,data);
        if(request!=EXPORT)return;
        String value=pendingExport;pendingExport=null;updateReportButtons();
        if(code!=RESULT_OK)return;
        if(value==null){Toast.makeText(this,"Brouillon perdu après arrêt du processus. Relancez l’export.",Toast.LENGTH_LONG).show();return;}
        if(data==null||data.getData()==null){Toast.makeText(this,"Destination indisponible",Toast.LENGTH_LONG).show();return;}
        Context app=getApplicationContext();Uri destination=data.getData();
        if(!"content".equals(destination.getScheme())||destination.getAuthority()==null){Toast.makeText(this,"Destination non autorisée",Toast.LENGTH_LONG).show();return;}
        Handler main=new Handler(Looper.getMainLooper());
        // The chosen provider may be remote/slow. No Activity captured by the worker.
        try {
            if(!REPORT_IO.export(value,()->app.getContentResolver().openOutputStream(destination,"wt"),
                    ok->main.post(()->Toast.makeText(app,ok?"Rapport enregistré":"Échec de l’enregistrement",Toast.LENGTH_LONG).show())))
                Toast.makeText(this,"Enregistrement déjà en cours",Toast.LENGTH_SHORT).show();
        }catch(RuntimeException e){Toast.makeText(this,"Échec de l’enregistrement",Toast.LENGTH_LONG).show();}
    }
    @Override protected void onResume(){super.onResume();resumed=true;if(probeStatus!=null)probeStatus.setText(probe().status());if(enduranceStatus!=null)enduranceStatus.setText(endurance().status());}
    @Override protected void onPause(){resumed=false;reportGeneration++;super.onPause();}
    @Override protected void onDestroy(){Thread t=worker;if(t!=null)t.interrupt();super.onDestroy();}
}

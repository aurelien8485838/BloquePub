package fr.bloquepub.app;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.Toast;

/** Shared, user-triggered diagnostics; not an independently launchable component. */
abstract class SecurityDiagnosticActivity extends Activity {
    private boolean securityResumed;
    private long permissionsRequest;
    private static final int SECURITY_EXPORT=12;
    private static final ReportIo SECURITY_REPORT_IO=new ReportIo();
    // Deliberately not saved in Bundle: a recreated activity must request a fresh export.
    private String pendingSecurityReport;
    private void visiblePermissions(){
        if(!securityResumed||isFinishing()||isDestroyed())return;
        final long request=++permissionsRequest;
        Context app=getApplicationContext();
        new Thread(()->{
            java.util.Map<String,String> rows=new java.util.TreeMap<>();
            boolean partial=false;
            AppPermissionCheck.Summary summary=new AppPermissionCheck.Summary();
            try {
                PackageManager pm=app.getPackageManager();
                Intent launcher=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
                for(android.content.pm.ResolveInfo a:pm.queryIntentActivities(launcher,0)){
                    if(a.activityInfo==null||a.activityInfo.packageName==null){partial=true;continue;}
                    String pkg=a.activityInfo.packageName;
                    if(rows.containsKey(pkg))continue;
                    if(rows.size()>=500){partial=true;break;}
                    AppPermissionCheck.Observation observation;
                    try{
                        android.content.pm.PackageInfo info=pm.getPackageInfo(pkg,PackageManager.GET_PERMISSIONS);
                        observation=AppPermissionCheck.inspect(info.requestedPermissions,info.requestedPermissionsFlags,
                                android.content.pm.PackageInfo.REQUESTED_PERMISSION_GRANTED);
                    }catch(PackageManager.NameNotFoundException|RuntimeException e){observation=AppPermissionCheck.unknown();}
                    summary.add(observation);
                    rows.put(pkg,observation.detail);
                }
            }catch(RuntimeException e){partial=true;}
            String heading="Applications visibles via le lanceur uniquement (inventaire non exhaustif). Les autorisations ne prouvent ni utilisation ni infection. ";
            final String aggregate=summary.report(partial);
            final String message=heading+(partial?"Résultat partiel. ":"")+rows.size()+" applications observées. Sélectionnez une application pour consulter ses paramètres.";
            String[] packages=rows.keySet().toArray(new String[0]);
            String[] entries=new String[packages.length+1];
            entries[0]=message;
            for(int i=0;i<packages.length;i++)entries[i+1]=packages[i]+"\n"+rows.get(packages[i]);
            runOnUiThread(()->{
                if(isFinishing()||isDestroyed()||!securityResumed||request!=permissionsRequest)return;
                new AlertDialog.Builder(this).setTitle("Permissions visibles — inventaire partiel")
                    .setItems(entries,(dialog,which)->{
                        if(which==0)return;
                        try{startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.fromParts("package",packages[which-1],null)));}
                        catch(RuntimeException e){Toast.makeText(this,"Paramètres indisponibles.",Toast.LENGTH_SHORT).show();}
                    }).setPositiveButton("Fermer",null).setNeutralButton("Bilan agrégé",(dialog,which)->
                        new AlertDialog.Builder(this).setTitle("Bilan agrégé des permissions").setMessage(aggregate)
                            .setPositiveButton("Fermer",null).setNeutralButton("Exporter TXT",(d,w)->exportSecurityReport(aggregate,"Pepouze-permissions.txt")).show()).show();
            });
        },"bp-visible-permissions").start();
    }
    private void exportSecurityReport(String report,String filename){
        if(!securityResumed||isFinishing()||isDestroyed())return;
        if(pendingSecurityReport!=null||SECURITY_REPORT_IO.busy()){
            Toast.makeText(this,"Export déjà en cours.",Toast.LENGTH_SHORT).show();return;
        }
        new AlertDialog.Builder(this).setTitle("Exporter le bilan de sécurité")
            .setMessage("Le fichier contient uniquement le bilan affiché, sans identifiant d’application ni d’administrateur. Le fournisseur de fichiers choisi peut le conserver ou le synchroniser.")
            .setNegativeButton("Annuler",null).setPositiveButton("Choisir la destination",(dialog,which)->{
                if(!securityResumed||isFinishing()||isDestroyed()||pendingSecurityReport!=null||SECURITY_REPORT_IO.busy())return;
                pendingSecurityReport=report;
                try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("text/plain").putExtra(Intent.EXTRA_TITLE,filename),SECURITY_EXPORT);}
                catch(RuntimeException e){pendingSecurityReport=null;Toast.makeText(this,"Sélecteur de fichiers indisponible.",Toast.LENGTH_LONG).show();}
            }).show();
    }
    private void receiveSecurityExport(int code,Intent data){
        String report=pendingSecurityReport;pendingSecurityReport=null;
        if(code!=RESULT_OK)return;
        if(report==null){Toast.makeText(this,"Bilan perdu. Relancez l’analyse et l’export.",Toast.LENGTH_LONG).show();return;}
        Uri destination=data==null?null:data.getData();
        if(destination==null||!"content".equals(destination.getScheme())||destination.getAuthority()==null||destination.getAuthority().isEmpty()){
            Toast.makeText(this,"Destination indisponible ou non autorisée.",Toast.LENGTH_LONG).show();return;
        }
        Context app=getApplicationContext();Handler main=new Handler(Looper.getMainLooper());
        try{
            if(!SECURITY_REPORT_IO.export(report,()->app.getContentResolver().openOutputStream(destination,"wt"),
                    ok->main.post(()->Toast.makeText(app,ok?"Bilan enregistré":"Échec de l’enregistrement : fichier éventuellement incomplet",Toast.LENGTH_LONG).show())))
                Toast.makeText(this,"Export déjà en cours.",Toast.LENGTH_SHORT).show();
        }catch(RuntimeException e){Toast.makeText(this,"Échec de l’enregistrement.",Toast.LENGTH_LONG).show();}
    }
    protected final void deviceSecurity(){
        if(!securityResumed||isFinishing()||isDestroyed())return;
        // Called only on explicit user action; no storage or network access.
        Boolean secure=DeviceSecurityCheck.observe(()->{
            KeyguardManager manager=getSystemService(KeyguardManager.class);
            return manager==null?null:manager.isDeviceSecure();
        });
        Integer encryption=DeviceSecurityCheck.observe(()->{
            android.app.admin.DevicePolicyManager manager=getSystemService(android.app.admin.DevicePolicyManager.class);
            return manager==null?null:manager.getStorageEncryptionStatus();
        });
        Boolean admins=DeviceSecurityCheck.observe(()->{
            android.app.admin.DevicePolicyManager manager=getSystemService(android.app.admin.DevicePolicyManager.class);
            if(manager==null)return null;
            java.util.List<android.content.ComponentName> active=manager.getActiveAdmins();
            return active!=null&&!active.isEmpty();
        });
        String report=DeviceSecurityCheck.report(secure,Build.VERSION.SECURITY_PATCH,
                DeviceSecurityCheck.observe(java.time.LocalDate::now),encryption,admins);
        new AlertDialog.Builder(this).setTitle("Bilan de sécurité Android").setMessage(report)
                .setPositiveButton("Fermer",null)
                .setNegativeButton("Applications visibles",(dialog,which)->visiblePermissions())
                .setNeutralButton("Actions",(dialog,which)->new AlertDialog.Builder(this)
                    .setTitle("Actions du bilan de sécurité")
                    .setItems(new String[]{"Exporter TXT","Paramètres Android"},(d,w)->{
                        if(w==0){new AlertDialog.Builder(this).setTitle("Aperçu du rapport").setMessage(report)
                            .setNegativeButton("Annuler",null).setPositiveButton("Exporter TXT",(preview,choice)->exportSecurityReport(report,"Pepouze-securite-android.txt")).show();return;}
                        try{startActivity(new Intent(Settings.ACTION_SETTINGS));}
                        catch(RuntimeException e){Toast.makeText(this,"Ouvrez les paramètres Android manuellement.",Toast.LENGTH_LONG).show();}
                    }).setNegativeButton("Annuler",null).show()).show();
    }
    protected final void cyberSelfTest(AuditCampaign slot,java.util.function.BooleanSupplier idle){
        if(!securityResumed||isFinishing()||isDestroyed()||!slot.acquire())return;
        final long request=++permissionsRequest;
        try{new Thread(()->{
            String result;
            try{result=CyberSelfTest.report(CyberSelfTest.run());}
            finally{slot.release();}
            runOnUiThread(()->{
                if(!securityResumed||isFinishing()||isDestroyed()||request!=permissionsRequest||!idle.getAsBoolean())return;
                new AlertDialog.Builder(this).setTitle("Autotests cyberprotection DNS").setMessage(result)
                    .setPositiveButton("Fermer",null).setNeutralButton("Exporter TXT",(d,w)->exportSecurityReport(result,"Pepouze-autotests-cyber.txt")).show();
            });
        },"bp-cyber-selftest").start();}catch(RuntimeException e){slot.release();Toast.makeText(this,"Démarrage des autotests impossible.",Toast.LENGTH_SHORT).show();}
    }
    @Override protected void onResume(){super.onResume();securityResumed=true;}
    @Override protected void onPause(){securityResumed=false;permissionsRequest++;super.onPause();}
    @Override protected void onActivityResult(int request,int code,Intent data){
        super.onActivityResult(request,code,data);
        if(request==SECURITY_EXPORT)receiveSecurityExport(code,data);
    }
}

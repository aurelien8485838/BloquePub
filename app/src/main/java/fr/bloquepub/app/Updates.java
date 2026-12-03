package fr.bloquepub.app;
import android.content.*;
import android.content.pm.*;
import android.os.Build;
import org.json.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;

final class Updates {
    static final String BASE="https://github.com/aurelien8485838/BloquePub/releases/download/";
    static final String API="https://api.github.com/repos/aurelien8485838/BloquePub/releases/latest";
    static File apk(Context c){return new File(c.getFilesDir(),"update.apk");}
    static long version(PackageInfo p){return Build.VERSION.SDK_INT>=28?p.getLongVersionCode():p.versionCode;}
    static Set<String> signatures(PackageInfo p){Set<String> s=new HashSet<>();Signature[] a=Build.VERSION.SDK_INT>=28?(p.signingInfo==null?null:p.signingInfo.getApkContentsSigners()):p.signatures;if(a!=null)for(Signature x:a)s.add(x.toCharsString());return s;}
    static boolean valid(Context c,File f){try{
        int flags=Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
        PackageManager pm=c.getPackageManager();PackageInfo current=pm.getPackageInfo(c.getPackageName(),flags), next=pm.getPackageArchiveInfo(f.getPath(),flags);
        return next!=null&&c.getPackageName().equals(next.packageName)&&version(next)>version(current)&&!signatures(current).isEmpty()&&signatures(current).equals(signatures(next));
    }catch(Exception e){return false;}}
    static synchronized void cleanup(Context c){
        // Same monitor as check(): never remove a download while it is being written.
        new File(c.getFilesDir(),"update.part.apk").delete();
        File f=apk(c);if(f.exists()&&!valid(c,f)&&f.delete())c.revokeUriPermission(ApkProvider.URI,Intent.FLAG_GRANT_READ_URI_PERMISSION);
    }
    static synchronized String check(Context c)throws Exception{
        javax.net.ssl.HttpsURLConnection con;
        try{con=Net.get(API,false);}catch(Net.HttpStatusException e){if(e.status==404)return "Aucune publication accessible";throw e;}
        JSONObject json;try{json=new JSONObject(new String(Net.read(con.getInputStream(),1024*1024),"UTF-8"));}finally{con.disconnect();}
        String tag=json.getString("tag_name");if(!tag.matches("v[0-9]+\\.[0-9]+\\.[0-9]+")||json.optBoolean("prerelease")||json.optBoolean("draft"))return "Publication non éligible";
        String installed=c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName;
        if(!newer(tag.substring(1),installed))return "Aucune version plus récente";
        JSONArray assets=json.getJSONArray("assets");String digest=null;boolean found=false;
        for(int i=0;i<assets.length();i++){JSONObject a=assets.getJSONObject(i);if(a.getString("name").equals("BloquePub.apk")){found=true;digest=a.optString("digest","");}}
        if(!found)return "APK officiel absent";
        File f=apk(c);if(valid(c,f)&&tag.substring(1).equals(archiveVersion(c,f))){Notifications.update(c);return "Mise à jour vérifiée, prête à installer";}
        if(digest==null||!digest.matches("sha256:[0-9a-fA-F]{64}")){
            con=Net.get(BASE+tag+"/BloquePub.apk.sha256",true);
            try{String checksum=new String(Net.read(con.getInputStream(),1024),java.nio.charset.StandardCharsets.US_ASCII).trim();
                if(!checksum.matches("[0-9a-fA-F]{64}\\s+\\*?BloquePub\\.apk"))throw new IOException("Empreinte absente ou invalide");
                digest="sha256:"+checksum.substring(0,64);
            }finally{con.disconnect();}
        }
        File tmp=new File(c.getFilesDir(),"update.part.apk");con=Net.get(BASE+tag+"/BloquePub.apk",true);
        try{
            try(InputStream in=con.getInputStream();FileOutputStream out=new FileOutputStream(tmp)){Net.copy(in,out,30*1024*1024);out.getFD().sync();}
            if(!digest.substring(7).equalsIgnoreCase(sha(tmp)))throw new IOException("SHA-256 incorrect");
            if(!valid(c,tmp)||!tag.substring(1).equals(archiveVersion(c,tmp)))throw new IOException("Signature, paquet ou version invalide");
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            if(!tmp.renameTo(f))throw new IOException("Enregistrement impossible");Notifications.update(c);return "Mise à jour vérifiée, prête à installer";
        }finally{con.disconnect();tmp.delete();}
    }
    static String archiveVersion(Context c,File f){PackageInfo p=c.getPackageManager().getPackageArchiveInfo(f.getPath(),0);return p==null?"":p.versionName;}
    static boolean newer(String a,String b){try{String[] x=a.split("\\."),y=b.split("\\.");if(x.length!=3||y.length!=3)return false;for(int i=0;i<3;i++){int cmp=Integer.compare(Integer.parseInt(x[i]),Integer.parseInt(y[i]));if(cmp!=0)return cmp>0;}}catch(Exception ignored){}return false;}
    static String sha(File f)throws Exception{MessageDigest d=MessageDigest.getInstance("SHA-256");try(InputStream in=new FileInputStream(f)){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)d.update(b,0,n);}StringBuilder s=new StringBuilder();for(byte x:d.digest())s.append(String.format(Locale.ROOT,"%02x",x&255));return s.toString();}
}

package fr.bloquepub.app;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;
public final class ApkProvider extends ContentProvider {
    static final Uri URI=Uri.parse("content://"+BuildConfig.APPLICATION_ID+".apk/BloquePub.apk");
    @Override public boolean onCreate(){return true;}
    @Override public String getType(Uri u){return URI.equals(u)?"application/vnd.android.package-archive":null;}
    @Override public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{if(!URI.equals(u)||!"r".equals(mode))throw new FileNotFoundException();return ParcelFileDescriptor.open(Updates.apk(getContext()),ParcelFileDescriptor.MODE_READ_ONLY);}
    @Override public Cursor query(Uri u,String[] p,String s,String[] a,String sort){if(!URI.equals(u))return null;if(p==null)p=new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};MatrixCursor c=new MatrixCursor(p);Object[] row=new Object[p.length];for(int i=0;i<p.length;i++){if(p[i].equals(OpenableColumns.DISPLAY_NAME))row[i]="BloquePub.apk";if(p[i].equals(OpenableColumns.SIZE))row[i]=Updates.apk(getContext()).length();}c.addRow(row);return c;}
    @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    @Override public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
    @Override public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
}

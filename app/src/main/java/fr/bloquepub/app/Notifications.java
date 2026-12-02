package fr.bloquepub.app;
import android.app.*;
import android.content.*;
final class Notifications {
    static void channels(Context c){NotificationManager n=c.getSystemService(NotificationManager.class);n.createNotificationChannel(new NotificationChannel("vpn","Protection DNS",NotificationManager.IMPORTANCE_LOW));n.createNotificationChannel(new NotificationChannel("updates","Mises à jour",NotificationManager.IMPORTANCE_DEFAULT));}
    static PendingIntent main(Context c){return PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);}
    static void update(Context c){channels(c);try{c.getSystemService(NotificationManager.class).notify(2,new Notification.Builder(c,"updates").setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle("BloquePub : mise à jour disponible").setContentText("Ouvrir pour installer la version téléchargée").setContentIntent(main(c)).setAutoCancel(true).build());}catch(SecurityException ignored){}}
}

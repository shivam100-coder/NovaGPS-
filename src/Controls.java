package in.novacraft.novagps;
import android.content.*;
import android.app.*;
import android.os.*;

final class Controls {
    static NotificationManager manager(Context c){
        NotificationManager m=c.getSystemService(NotificationManager.class);
        m.createNotificationChannel(new NotificationChannel("session","GPS simulation",NotificationManager.IMPORTANCE_LOW));
        return m;
    }
    static boolean enabled(Context c){
        NotificationManager m=manager(c);
        return m.areNotificationsEnabled() && m.getNotificationChannel("session").getImportance()!=NotificationManager.IMPORTANCE_NONE;
    }
    static PendingIntent action(Context c,String command){
        Intent i=new Intent(c,Engine.class).setAction(command);
        if("start".equals(command))return PendingIntent.getForegroundService(c,1,i,PendingIntent.FLAG_IMMUTABLE);
        return PendingIntent.getService(c,2,i,PendingIntent.FLAG_IMMUTABLE);
    }
    static Notification.Builder base(Context c){
        PendingIntent open=PendingIntent.getActivity(c,1,new Intent(c,Main.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(c,"session").setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setVisibility(Notification.VISIBILITY_PRIVATE).setOnlyAlertOnce(true).setContentIntent(open);
    }
    static void ready(Context c,String summary){
        if(!enabled(c))return;
        manager(c).notify(8,base(c).setContentTitle("NovaGPS • Ready to start")
            .setContentText(summary).setAutoCancel(false)
            .addAction(android.R.drawable.ic_media_play,"Start",action(c,"start")).build());
    }
    static Notification running(Engine e){
        SessionStats s=e.stats;
        Notification.Builder b=base(e).setOngoing(true)
            .setContentTitle(e.paused?"NovaGPS • Paused at pin":"NovaGPS • Mock GPS active")
            .setContentText((s.deadline>0?"Auto-stop ":"Session ")+(s.level>=0?"• Battery "+s.level+"%":""))
            .setUsesChronometer(true).setChronometerCountDown(s.deadline>0)
            .setWhen(System.currentTimeMillis()-SystemClock.elapsedRealtime()+(s.deadline>0?s.deadline:s.started));
        if(e.paused)b.addAction(android.R.drawable.ic_media_play,"Resume",action(e,"resume"));
        else b.addAction(android.R.drawable.ic_media_pause,"Pause",action(e,"pause"));
        return b.addAction(android.R.drawable.ic_delete,"Stop",action(e,"stop")).build();
    }
}

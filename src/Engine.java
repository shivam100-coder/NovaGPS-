package in.novacraft.novagps;
import android.app.*;
import android.os.*;
import android.location.*;
import android.content.*;
import org.json.*;

public class Engine extends Service {
    static Engine active;
    static String error="";
    LocationManager manager;
    final FusedSession fused=new FusedSession();
    Handler handler=new Handler(Looper.getMainLooper());
    Track track;
    float speed,accuracy;
    double altitude;
    long last,end;
    boolean paused,installed;
    static final String GPS="gps";
    public IBinder onBind(Intent i){return null;}
    public int onStartCommand(Intent i,int flags,int id){
        if(i==null || "stop".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
        if(active!=null)return START_NOT_STICKY;
        try{
            error="";
            JSONObject data=new JSONObject(getSharedPreferences("state",0).getString("session",""));
            JSONArray pts=data.getJSONArray("points");
            double[][] coords=new double[pts.length()][2];
            for(int k=0;k<coords.length;k++)for(int j=0;j<2;j++)coords[k][j]=pts.getJSONArray(k).getDouble(j);
            track=new Track(coords,data.getBoolean("loop"));
            speed=(float)data.getDouble("speed")/3.6f;
            accuracy=(float)data.getDouble("accuracy");
            altitude=data.getDouble("altitude");
            int mins=data.getInt("timer");
            last=SystemClock.elapsedRealtime();
            if(mins>0)end=last+mins*60000L;
            NotificationManager nm=getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel("session","GPS simulation",NotificationManager.IMPORTANCE_LOW));
            PendingIntent stop=PendingIntent.getService(this,0,new Intent(this,Engine.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE);
            PendingIntent open=PendingIntent.getActivity(this,1,new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE);
            startForeground(7,new Notification.Builder(this,"session").setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentTitle("NovaGPS • Mock GPS active").setContentText("Tap to manage your test session").setOngoing(true)
                .setContentIntent(open).addAction(android.R.drawable.ic_delete,"Stop",stop).build());
            manager=getSystemService(LocationManager.class);
            manager.addTestProvider(GPS,false,true,false,false,true,true,true,Criteria.POWER_HIGH,Criteria.ACCURACY_FINE);
            installed=true;
            manager.setTestProviderEnabled(GPS,true);
            active=this;
            if(data.optBoolean("google",true))fused.start(this);
            tick.run();
        }catch(Exception ex){fail(ex);}
        return START_NOT_STICKY;
    }
    void fail(Exception e){
        error="GPS stopped • Check location access and Select mock location app in Developer options. "+e.getClass().getSimpleName();
        stopSelf();
    }
    Runnable tick=new Runnable(){public void run(){
        try{
            long now=SystemClock.elapsedRealtime();
            if(end>0 && now>=end){stopSelf();return;}
            if(!paused)track.advance(speed*Math.min(2,(now-last)/1000.0));
            last=now;
            Location l=new Location(GPS);
            l.setLatitude(track.lat); l.setLongitude(track.lon); l.setAccuracy(accuracy); l.setAltitude(altitude);
            l.setSpeed(paused||track.done||track.points.length==1?0:speed);
            l.setBearing((float)track.bearing);
            l.setTime(System.currentTimeMillis()); l.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
            manager.setTestProviderLocation(GPS,l);
            fused.update(l);
            handler.postDelayed(this,750);
        }catch(Exception e){fail(e);}
    }};
    public void onDestroy(){
        handler.removeCallbacks(tick);
        fused.close();
        if(installed)try{manager.removeTestProvider(GPS);}catch(Exception ignored){}
        active=null;
        stopForeground(true);super.onDestroy();
    }
}

package in.novacraft.novagps;
import android.app.*;
import android.os.*;
import android.location.*;
import android.content.*;
import org.json.*;

public class Engine extends Service {
    static Engine active;
    static String error="";
    Providers providers;
    final FusedSession fused=new FusedSession();
    Handler handler=new Handler(Looper.getMainLooper());
    Track track;
    float speed,accuracy;
    double altitude;
    long last,nextRenew,lastNotice;
    SessionStats stats;
    PowerManager.WakeLock wake;
    PendingIntent alarm;
    String reason="Stopped";
    boolean registered;
    final BroadcastReceiver battery=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){
            stats.battery(i.getIntExtra("level",-1),i.getIntExtra("scale",0),i.getIntExtra("plugged",0)!=0);
        }
    };
    void finishSession(String message){reason=message;stopSelf();}
    void refresh(){if(active==this)Controls.manager(this).notify(7,Controls.running(this));}
    void pause(boolean value){
        paused=value;
        last=SystemClock.elapsedRealtime();
        refresh();
    }
    void schedule(){
        AlarmManager am=getSystemService(AlarmManager.class);
        if(alarm!=null)am.cancel(alarm);
        if(stats.deadline>0){
            alarm=PendingIntent.getBroadcast(this,3,new Intent(this,Timeout.class),PendingIntent.FLAG_IMMUTABLE);
            am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,stats.deadline,alarm);
        }
    }
    void keepAwake(long now){
        if(wake!=null && (now>=nextRenew || !wake.isHeld())){
            wake.acquire(10*60000L);
            nextRenew=now+5*60000L;
        }
    }
    void report(JSONObject o) throws JSONException{
        long now=SystemClock.elapsedRealtime();
        o.put("left",stats.remaining(now)).put("run", (now-stats.started)/1000)
            .put("age",now-stats.heartbeat).put("updates",stats.updates).put("health",stats.health(now))
            .put("gaps",stats.gaps).put("longest",stats.longest).put("awake",wake!=null&&wake.isHeld())
            .put("level",stats.level).put("baseline",stats.baseline).put("charging",stats.charging);
    }
    boolean paused;
    static final String GPS="gps";
    public IBinder onBind(Intent i){return null;}
    public int onStartCommand(Intent i,int flags,int id){
        String cmd=i==null?"stop":i.getAction();
        if("stop".equals(cmd)){finishSession("Stopped");return START_NOT_STICKY;}
        if("pause".equals(cmd)||"resume".equals(cmd)){
            if(active==this)pause("pause".equals(cmd));else stopSelf();
            return START_NOT_STICKY;
        }
        if(active!=null)return START_NOT_STICKY;
        if(Restore.busy){stopSelf();return START_NOT_STICKY;}
        Restore.invalidate();
        try{
            error="";
            SharedPreferences prefs=getSharedPreferences("state",0);
            boolean shortcut="start".equals(cmd);
            String raw=prefs.getString(shortcut?"shortcut":"session","");
            JSONObject data=new JSONObject(raw);
            stats=new SessionStats(SystemClock.elapsedRealtime(),data.getInt("timer"));
            Controls.manager(this).cancel(8);
            startForeground(7,Controls.running(this));
            if(!getSystemService(LocationManager.class).isProviderEnabled(GPS))throw new IllegalStateException();
            if(shortcut)prefs.edit().putString("session",raw).apply();
            JSONArray pts=data.getJSONArray("points");
            double[][] coords=new double[pts.length()][2];
            for(int k=0;k<coords.length;k++)for(int j=0;j<2;j++)coords[k][j]=pts.getJSONArray(k).getDouble(j);
            track=new Track(coords,data.getBoolean("loop"));
            speed=(float)data.getDouble("speed")/3.6f;
            accuracy=(float)data.getDouble("accuracy");
            altitude=data.getDouble("altitude");
            last=stats.started;
            registerReceiver(battery,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            registered=true;
            if(data.optBoolean("screenOff",true)){
                wake=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"NovaGPS:Simulation");
                wake.setReferenceCounted(false);
                keepAwake(last);
            }
            schedule();
            providers=new Providers(getSystemService(LocationManager.class));
            providers.start(data.optBoolean("multi",true));
            active=this;
            prefs.edit().putBoolean("running",true).apply();
            if(data.optBoolean("google",true))fused.start(this);
            tick.run();
        }catch(Exception ex){fail(ex);}
        return START_NOT_STICKY;
    }
    void fail(Exception e){
        error="GPS stopped • Check location access and Select mock location app in Developer options. "+e.getClass().getSimpleName();
        finishSession("Service error");
    }
    Runnable tick=new Runnable(){public void run(){
        try{
            long now=SystemClock.elapsedRealtime();
            if(stats.expired(now)){finishSession("Timer finished");return;}
            keepAwake(now);
            if(!paused)track.advance(speed*Math.min(2,(now-last)/1000.0));
            last=now;
            Location l=new Location(GPS);
            l.setLatitude(track.lat); l.setLongitude(track.lon); l.setAccuracy(accuracy); l.setAltitude(altitude);
            l.setSpeed(paused||track.done||track.points.length==1?0:speed);
            l.setBearing((float)track.bearing);
            l.setTime(System.currentTimeMillis()); l.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
            providers.publish(l);
            fused.update(l);
            stats.pulse(now);
            if(lastNotice==0 || now-lastNotice>=30000){refresh();lastNotice=now;}
            handler.postDelayed(this,stats.deadline==0?750:Math.min(750,stats.deadline-now));
        }catch(Exception e){fail(e);}
    }};
    public void onDestroy(){
        handler.removeCallbacks(tick);
        if(alarm!=null)getSystemService(AlarmManager.class).cancel(alarm);
        if(registered)unregisterReceiver(battery);
        if(wake!=null && wake.isHeld())wake.release();
        fused.close();
        if(providers!=null && !providers.close())error="Reset incomplete. Clear the mock app selection in Developer options.";
        SharedPreferences prefs=getSharedPreferences("state",0);
        if(stats!=null){
            String summary=reason+" • "+((SystemClock.elapsedRealtime()-stats.started)/1000)+"s • "+stats.gaps+" gaps";
            if(stats.level>=0)summary+=" • "+stats.baseline+"% → "+stats.level+"%";
            prefs.edit().putBoolean("running",false).putString("summary",summary).apply();
        }
        active=null;
        stopForeground(true);
        if(prefs.contains("shortcut"))Controls.ready(this,prefs.getString("description","Saved session"));
        super.onDestroy();
    }
}

package in.novacraft.novagps;

import android.content.*;
import android.location.*;
import android.os.*;
import com.google.android.gms.location.CurrentLocationRequest;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

/** One explicit, foreground-only device location check. Never persists coordinates. */
final class Restore {
    static String status="";
    static boolean busy;
    private static int generation;
    private static CancellationTokenSource token;
    private static final Handler ui=new Handler(Looper.getMainLooper());
    private static final String HELP="Reset not confirmed. In Developer options set Select mock location app to None, then retry.";
    private static final String NO_FIX="No fresh real fix yet. Turn on Location, allow precise access, move near a window and retry.";
    static void invalidate(){
        generation++;
        busy=false;
        status="";
        if(token!=null){token.cancel();token=null;}
    }
    private static boolean valid(int id){return id==generation && busy;}
    private static void finish(int id,String text){
        if(!valid(id))return;
        busy=false;
        status=text;
        if(token!=null){token.cancel();token=null;}
    }
    static void start(Main activity){
        if(busy)return;
        invalidate();
        final int id=generation;
        busy=true;
        status="Stopping simulation…";
        activity.stopService(new Intent(activity,Engine.class));
        ui.postDelayed(()->finish(id,"Reset timed out. Check Developer options and retry."),32000);
        waitForStop(activity,id);
    }
    static void waitForStop(Main a,int id){
        if(!valid(id))return;
        if(Engine.active!=null){ui.postDelayed(()->waitForStop(a,id),120);return;}
        try{
            if(!a.mock()){check(a,id);return;}
            LocationManager lm=a.getSystemService(LocationManager.class);
            boolean clean=true;
            for(String provider:new String[]{"gps","network","fused"}){
                try{lm.removeTestProvider(provider);}
                catch(IllegalArgumentException absent){/* No test provider registered. */}
                catch(RuntimeException ex){clean=false;}
            }
            if(!clean){finish(id,HELP);return;}
            status="Turning off Google mock location…";
            LocationServices.getFusedLocationProviderClient(a.getApplicationContext())
                .setMockMode(false).addOnCompleteListener(task->{
                    if(!valid(id))return;
                    if(task.isSuccessful())check(a,id);
                    else finish(id,HELP);
                });
        }catch(RuntimeException | LinkageError ex){finish(id,HELP);}
    }
    static void check(Main a,int id){
        if(!valid(id))return;
        if(!a.visible){finish(id,"Open NovaGPS and retry to verify your location.");return;}
        try{
            if(!a.granted(android.Manifest.permission.ACCESS_FINE_LOCATION) || !a.gps()){
                finish(id,NO_FIX);return;
            }
            status="Waiting for a fresh device location…";
            long start=SystemClock.elapsedRealtimeNanos();
            CurrentLocationRequest req=new CurrentLocationRequest.Builder()
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY).setMaxUpdateAgeMillis(0).setDurationMillis(20000).build();
            token=new CancellationTokenSource();
            LocationServices.getFusedLocationProviderClient(a.getApplicationContext())
                .getCurrentLocation(req,token.getToken()).addOnCompleteListener(task->{
                    if(!valid(id))return;
                    Location point=task.isSuccessful()?task.getResult():null;
                    if(point==null){finish(id,NO_FIX);return;}
                    if(point.isFromMockProvider()){finish(id,HELP);return;}
                    if(!RealFix.valid(false,point.getElapsedRealtimeNanos(),start,SystemClock.elapsedRealtimeNanos(),point.getAccuracy())){
                        finish(id,NO_FIX);return;
                    }
                    finish(id,"Real location checked • Accuracy ±"+Math.ceil(point.getAccuracy())+" m. Check the WhatsApp preview before sharing.");
                    ui.postDelayed(()->{if(id==generation)status="Check again for a fresh location.";},60000);
                });
        }catch(RuntimeException | LinkageError ex){finish(id,"Check Google Play services and location permission, then retry.");}
    }
}

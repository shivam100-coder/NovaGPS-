package in.novacraft.novagps;

import android.content.Context;
import android.location.Location;
import android.os.SystemClock;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;

/** All callbacks and service lifecycle events run on the main thread. */
final class FusedSession {
    private FusedLocationProviderClient client;
    private boolean ready, sending, closed, checking;
    private long lastRead, lastWrite, started;
    private String status="Connecting…";
    private String check="";
    private static FusedSession current;

    void start(Context context) {
        current=this;
        started=SystemClock.elapsedRealtime();
        try {
            client=LocationServices.getFusedLocationProviderClient(context.getApplicationContext());
            client.setMockMode(true).addOnCompleteListener(result -> {
                if(closed || current!=this) return;
                ready=result.isSuccessful();
                status=ready?"Sending first point…":"Unavailable • "+reason(result);
            });
        } catch(RuntimeException | LinkageError e) {
            status="Unavailable • Check Google Play services";
        }
    }

    private String reason(Task<?> task) {
        Exception e=task.getException();
        if(e instanceof ApiException)return "Google error "+((ApiException)e).getStatusCode();
        return e==null?"Retry setup":e.getClass().getSimpleName();
    }

    void update(Location gps) {
        if(!ready || sending || closed)return;
        Location point=new Location(gps);
        point.setProvider("fused");
        try {
            sending=true;
            client.setMockLocation(point).addOnCompleteListener(result -> {
                sending=false;
                if(closed || current!=this)return;
                if(!result.isSuccessful()){
                    status="Update failed • "+reason(result);
                    check="";
                    return;
                }
                lastWrite=SystemClock.elapsedRealtime();
                status="Accepted";
                if(!checking && (lastRead==0 || lastWrite-lastRead>=3000))verify(point);
            });
        } catch(RuntimeException e) {
            sending=false;
            status="Update failed • Check permissions";
            check="";
        }
    }

    private void verify(Location point) {
        lastRead=lastWrite;
        checking=true;
        try {
            client.getLastLocation().addOnCompleteListener(task -> {
                checking=false;
                if(closed || current!=this)return;
                Location observed=task.isSuccessful()?task.getResult():null;
                // Never expose a real cached position in the UI or in saved history.
                boolean match=observed!=null && observed.isFromMockProvider()
                    && observed.getElapsedRealtimeNanos()>=point.getElapsedRealtimeNanos()
                    && observed.distanceTo(point)<=Math.max(5,point.getAccuracy());
                check=match?" • Mock verified":" • Readback unconfirmed";
            });
        } catch(RuntimeException e) {
            checking=false;
            check=" • Readback unavailable";
        }
    }

    String label(){
        long age=SystemClock.elapsedRealtime()-(lastWrite==0?started:lastWrite);
        if(age>12000 && (sending || status.equals("Connecting…") || status.equals("Accepted")))
            return "No recent confirmation • Restart GPS";
        return status+check;
    }

    void close(){
        closed=true;
        if(current!=this)return;
        current=null;
        if(client==null)return;
        try {
            client.setMockMode(false).addOnCompleteListener(task -> {
                if(!task.isSuccessful() && current==null)
                    Engine.error="Google mock mode reset failed. Clear mock app selection in Developer options.";
            });
        } catch(RuntimeException | LinkageError e) {
            Engine.error="Clear mock app selection in Developer options to reset location.";
        }
    }
}

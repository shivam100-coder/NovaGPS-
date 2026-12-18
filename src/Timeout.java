package in.novacraft.novagps;
import android.content.*;
import android.os.SystemClock;
public class Timeout extends BroadcastReceiver {
    public void onReceive(Context context,Intent intent){
        Engine e=Engine.active;
        if(e!=null && e.stats.expired(SystemClock.elapsedRealtime()))e.finishSession("Timer finished");
    }
}

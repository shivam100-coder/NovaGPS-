package in.novacraft.novagps;

import android.location.Criteria;
import android.location.Location;
import android.location.LocationManager;
import android.os.SystemClock;
import java.util.LinkedHashMap;
import java.util.Map;

/** Keep separate lifecycle and readback state for every Android test provider. */
final class Providers {
    private final LocationManager manager;
    private final Map<String,Channel> channels=new LinkedHashMap<>();
    private long lastCheck;
    private static final class Channel {
        boolean installed, enabled;
        String status="Starting";
    }
    Providers(LocationManager manager){this.manager=manager;}

    void start(boolean multi){
        enable("gps");
        if(multi){enable("network");enable("fused");}
        if(!channels.get("gps").enabled)throw new IllegalStateException("GPS unavailable");
    }
    private void enable(String name){
        Channel c=new Channel();
        channels.put(name,c);
        boolean satellite=name.equals("gps"), network=name.equals("network");
        try {
            manager.addTestProvider(name,network,satellite,network,false,true,true,true,
                satellite?Criteria.POWER_HIGH:Criteria.POWER_LOW,
                network?Criteria.ACCURACY_COARSE:Criteria.ACCURACY_FINE);
            c.installed=true;
            manager.setTestProviderEnabled(name,true);
            c.enabled=true;
        }catch(RuntimeException failure){
            c.status="Unavailable";
            remove(name,c);
        }
    }
    private boolean remove(String name,Channel c){
        c.enabled=false;
        if(!c.installed)return true;
        try{
            manager.removeTestProvider(name);
            c.installed=false;
            return true;
        }catch(RuntimeException failure){return false;}
    }
    void publish(Location point){
        long now=SystemClock.elapsedRealtime();
        boolean check=lastCheck==0 || now-lastCheck>=1500;
        if(check)lastCheck=now;
        for(Map.Entry<String,Channel> entry:channels.entrySet()){
            String name=entry.getKey();
            Channel c=entry.getValue();
            if(!c.enabled)continue;
            Location copy=new Location(point);
            copy.setProvider(name);
            try{
                manager.setTestProviderLocation(name,copy);
            }catch(RuntimeException failure){
                c.status="Update failed";
                remove(name,c);
                if(name.equals("gps"))throw failure;
                continue;
            }
            if(check)try{
                Location read=manager.getLastKnownLocation(name);
                if(read==null)c.status="No fix";
                else if(!read.isFromMockProvider())c.status="Non-mock";
                else if(Math.abs(read.getElapsedRealtimeNanos()-point.getElapsedRealtimeNanos())>2500000000L)c.status="Stale";
                else c.status=read.distanceTo(point)<=5?"Match":"Different";
            }catch(RuntimeException failure){c.status="Unconfirmed";}
        }
    }
    String report(){
        StringBuilder out=new StringBuilder();
        for(Map.Entry<String,Channel> entry:channels.entrySet()){
            if(out.length()>0)out.append("  ·  ");
            String name=entry.getKey();
            out.append(name.equals("gps")?"GPS":name.equals("network")?"Network":"Fused")
               .append(" ").append(entry.getValue().status);
        }
        return out.toString();
    }
    boolean close(){
        boolean clean=true;
        for(Map.Entry<String,Channel> entry:channels.entrySet())clean &= remove(entry.getKey(),entry.getValue());
        return clean;
    }
}

package android.location;
import java.util.*;
public class LocationManager {
    public Map<String,Location> fixes=new HashMap<>();
    public String blocked="", fail="", reset="", stale="", real="";
    public void addTestProvider(String n,boolean a,boolean b,boolean c,boolean d,boolean e,boolean f,boolean g,int h,int i){
        if(n.equals(blocked))throw new SecurityException();
        fixes.put(n,null);
    }
    public void setTestProviderEnabled(String n,boolean enabled){assert fixes.containsKey(n);}
    public void setTestProviderLocation(String n,Location l){
        if(n.equals(fail))throw new SecurityException();
        assert n.equals(l.name) && fixes.containsKey(n);
        fixes.put(n,l);
    }
    public Location getLastKnownLocation(String n){
        Location l=new Location(fixes.get(n));
        if(n.equals(stale))l.time=0;
        if(n.equals(real))l.mock=false;
        return l;
    }
    public void removeTestProvider(String n){
        if(n.equals(reset))throw new SecurityException();
        fixes.remove(n);
    }
}

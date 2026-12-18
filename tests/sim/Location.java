package android.location;
public class Location {
    public String name="gps";
    public long time=5000000000L;
    public boolean mock=true;
    public double lat=26.91741, lon=75.79;
    public Location(){}
    public Location(Location l){name=l.name;time=l.time;mock=l.mock;lat=l.lat;lon=l.lon;}
    public void setProvider(String n){name=n;}
    public boolean isFromMockProvider(){return mock;}
    public long getElapsedRealtimeNanos(){return time;}
    public float distanceTo(Location l){return lat==l.lat && lon==l.lon?0:100;}
}

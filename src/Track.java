package in.novacraft.novagps;

public class Track {
    public double[][] points;
    public double lat,lon,bearing;
    public int index;
    public boolean done,loop;
    public Track(double[][] p, boolean repeat){
        if(p.length<1 || p.length>10000)throw new IllegalArgumentException();
        for(double[] a:p)if(!(Math.abs(a[0])<=90 && Math.abs(a[1])<=180))throw new IllegalArgumentException();
        points=p; loop=repeat; lat=p[0][0]; lon=p[0][1];
    }
    public void advance(double meters){
        if(points.length==1 || done)return;
        int count=0;
        while(meters>0 && count++<=points.length){
            double[] next=points[(index+1)%points.length];
            double dy=(next[0]-lat)*111195;
            double delta=next[1]-lon;
            if(delta>180)delta-=360; else if(delta< -180)delta+=360;
            double dx=delta*111195*Math.cos(Math.toRadians((next[0]+lat)/2));
            double dist=Math.hypot(dx,dy);
            bearing=(Math.toDegrees(Math.atan2(dx,dy))+360)%360;
            if(dist>meters){
                lat+=(next[0]-lat)*meters/dist;
                lon+=delta*meters/dist;
                if(lon>180)lon-=360; else if(lon< -180)lon+=360;
                return;
            }
            meters-=dist; lat=next[0]; lon=next[1];
            index=(index+1)%points.length;
            if(!loop && index==points.length-1){done=true;return;}
        }
    }
}

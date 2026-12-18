package in.novacraft.novagps;
import android.location.*;
public class ProviderTest {
    public static void main(String[] args){
        LocationManager m=new LocationManager();
        Providers p=new Providers(m);
        Location fix=new Location();
        p.start(true);
        p.publish(fix);
        assert p.report().equals("GPS Match  ·  Network Match  ·  Fused Match");
        assert m.fixes.size()==3;
        fix.lat+=1;
        p.publish(fix);
        for(Location read:m.fixes.values())assert read.distanceTo(fix)==0;
        m.stale="network";m.real="fused";
        p.publish(fix);
        assert p.report().contains("Network Stale") && p.report().contains("Fused Non-mock");
        m.reset="gps";
        assert !p.close() && m.fixes.size()==1;
        m.reset="";
        assert p.close() && m.fixes.isEmpty();
        p=new Providers(m);
        m.blocked="network";m.fail="fused";
        p.start(true);p.publish(fix);
        assert p.report().contains("Network Unavailable") && p.report().contains("Fused Update failed");
        assert m.fixes.size()==1 && p.close();
        p=new Providers(m);p.start(false);p.publish(fix);
        assert p.report().equals("GPS Match") && p.close();
        System.out.println("Provider simulation tests passed");
    }
}

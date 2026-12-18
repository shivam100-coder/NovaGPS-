package in.novacraft.novagps;
public class SessionStatsTest {
 public static void main(String[] args){
    SessionStats s=new SessionStats(5000,1);
    assert !s.expired(64999) && s.expired(65000);
    assert s.remaining(64999)==1 && s.remaining(65000)==0;
    s.timer(64000,0);
    assert !s.expired(99999999) && s.remaining(65000)==0;
    s.timer(65000,1440);
    assert s.remaining(65000)==86400;
    try{s.timer(1,1441);throw new AssertionError();}catch(IllegalArgumentException expected){}
    s.battery(-1,0,false);
    assert s.level==-1;
    s.battery(165,200,false);s.battery(80,100,false);
    assert s.baseline==83 && s.level==80;
    s.battery(90,100,true);
    assert s.charging && s.baseline==83 && s.level==90;
    s.pulse(5750);s.pulse(6500);
    assert s.gaps==0 && s.health(12000).equals("Delayed");
    s.pulse(12500);
    assert s.gaps==1 && s.longest==6000 && s.updates==3 && s.health(12501).equals("Running");
    System.out.println("Timer, battery and heartbeat tests passed");
 }
}

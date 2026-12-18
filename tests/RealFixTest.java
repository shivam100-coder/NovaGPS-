package in.novacraft.novagps;
public class RealFixTest {
    public static void main(String[] args){
        long start=100000000000L, now=start+15000000000L;
        assert RealFix.valid(false,now-5000000,start,now,10);
        assert !RealFix.valid(true,now,start,now,5);
        assert !RealFix.valid(false,start-1,start,start+1,5);
        assert !RealFix.valid(false,start+1,start,now,5);
        assert !RealFix.valid(false,now+1,start,now,5);
        assert !RealFix.valid(false,now,start,now,Float.NaN);
        assert !RealFix.valid(false,now,start,now,0);
        System.out.println("Real fix validation passed");
    }
}

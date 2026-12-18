import in.novacraft.novagps.Pin;
import java.util.Locale;
class PinTest {
    public static void main(String[] args){
        Locale.setDefault(Locale.GERMANY);
        assert Pin.link(26.91741,75.79000).equals("https://www.google.com/maps/search/?api=1&query=26.9174100%2C75.7900000");
        assert Pin.link(-90,-180).endsWith("-90.0000000%2C-180.0000000");
        assert Pin.link(0,0).endsWith("0.0000000%2C0.0000000");
        for(double[] p:new double[][]{{Double.NaN,0},{91,1},{0,181},{1,Double.NEGATIVE_INFINITY}}){
            try{Pin.link(p[0],p[1]);throw new AssertionError();}catch(IllegalArgumentException expected){}
        }
        System.out.println("Pin tests passed");
    }
}

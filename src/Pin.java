package in.novacraft.novagps;
import java.util.Locale;

public final class Pin {
    public static String link(double lat,double lon) {
        if(!(Math.abs(lat)<=90 && Math.abs(lon)<=180))throw new IllegalArgumentException();
        return String.format(Locale.US,"https://www.google.com/maps/search/?api=1&query=%.7f%%2C%.7f",lat,lon);
    }
}

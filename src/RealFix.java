package in.novacraft.novagps;

/** Do not confirm a cached, future-dated or mock reading. */
final class RealFix {
    static boolean valid(boolean mock,long measured,long requested,long now,float accuracy){
        return !mock && measured>=requested && measured<=now && now-measured<=10000000000L
            && accuracy>0 && accuracy<Float.POSITIVE_INFINITY;
    }
}

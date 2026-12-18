import in.novacraft.novagps.Track;
class TrackTest {
    public static void main(String[] args){
        Track t=new Track(new double[][]{{0,0},{0,.001},{.001,.001}},false);
        t.advance(150);
        assert t.lat>0 && t.lat<.001 && t.lon==.001;
        t.advance(100);
        assert t.done && t.lat==.001;
        t=new Track(new double[][]{{0,179.999},{0,-179.999}},true);
        t.advance(300);
        assert !t.done && t.index==1 && t.lon < -179.999;
        t=new Track(new double[][]{{1,1},{1,1}},true);
        t.advance(100);
        assert t.lat==1 && !t.done;
        System.out.println("Track tests passed");
    }
}

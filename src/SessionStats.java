package in.novacraft.novagps;

final class SessionStats {
    final long started;
    long deadline, heartbeat, updates, gaps, longest;
    int baseline=-1, level=-1;
    boolean charging;

    SessionStats(long now,int minutes){
        started=heartbeat=now;
        timer(now,minutes);
    }
    void timer(long now,int minutes){
        if(minutes<0 || minutes>1440)throw new IllegalArgumentException();
        deadline=minutes==0?0:now+minutes*60000L;
    }
    boolean expired(long now){return deadline>0 && now>=deadline;}
    long remaining(long now){return Math.max(0,deadline-now+999)/1000;}
    void pulse(long now){
        long gap=now-heartbeat;
        if(gap>5000)gaps++;
        longest=Math.max(longest,gap);
        heartbeat=now;
        updates++;
    }
    String health(long now){
        if(now-heartbeat>5000)return "Delayed";
        if(updates==0)return "Starting";
        return "Running";
    }
    void battery(int raw,int scale,boolean plugged){
        if(scale<=0 || raw<0 || raw>scale)return;
        level=Math.round(100f*raw/scale);
        if(baseline<0)baseline=level;
        charging=plugged;
    }
}

package fr.bloquepub.app;

/** Bounded, process-local aggregate counters. No addresses, queries or history. */
public final class NetworkDiagnostics {
    public static final int UDP4=0, UDP6=1, TCP4=2, TCP6=3;
    private final long[][] rows=new long[4][7];
    private final int[] sessions=new int[2];
    private long rejectedPackets;
    public static int channel(boolean tcp,int family){
        if(family!=4&&family!=6)throw new IllegalArgumentException("family");
        return (tcp?2:0)+(family==6?1:0);
    }
    private static long plus(long a,long b){return Long.MAX_VALUE-a<b?Long.MAX_VALUE:a+b;}
    public synchronized void complete(int channel,boolean blocked,boolean failed,long millis){
        long[] r=rows[channel];r[0]=plus(r[0],1);
        if(blocked)r[1]=plus(r[1],1);
        if(failed)r[2]=plus(r[2],1);
        long ms=Math.max(0,Math.min(millis,300000));
        r[3]=plus(r[3],ms);r[4]=Math.max(r[4],ms);
    }
    public synchronized void rejected(int channel){rows[channel][5]=plus(rows[channel][5],1);}
    public synchronized void dropped(int channel){rows[channel][6]=plus(rows[channel][6],1);}
    public synchronized void invalidPacket(){rejectedPackets=plus(rejectedPackets,1);}
    public synchronized void sessions(int family,int count){sessions[channel(false,family)]=Math.max(0,Math.min(4,count));}
    public synchronized Snapshot snapshot(){
        long[][] copy=new long[4][];for(int i=0;i<4;i++)copy[i]=rows[i].clone();
        return new Snapshot(copy,sessions.clone(),rejectedPackets);
    }
    public static final class Snapshot {
        public final long[][] rows;public final int[] sessions;public final long invalidPackets;
        private Snapshot(long[][] r,int[] s,long p){rows=r;sessions=s;invalidPackets=p;}
        public long blocked(){long n=0;for(long[] r:rows)n=plus(n,r[1]);return n;}
        public long mean(int c){return rows[c][0]==0?0:rows[c][3]/rows[c][0];}
    }
}

import java.io.*;
import java.util.*;
import com.limelight.binding.input.vivopad.VivoGesture;
/** Replay normalized trace frames; no Android or Windows device needed. */
public final class DriftReplay implements VivoGesture.Sink {
    int x,y,v,h,av,ah,moveCount,down,up,right,events; boolean left;
    public void move(int i,int j){x+=i;y+=j;moveCount++;}
    public void scroll(int i,int j){if(left)throw new AssertionError("wheel during drag");v+=i;h+=j;av+=Math.abs(i);ah+=Math.abs(j);events++;}
    public void button(int b,boolean d){if(b==1){if(left==d)throw new AssertionError("left state");left=d;if(d)down++;else up++;}else if(b==3&&d)right++;}
    static void ok(boolean b,String m){if(!b)throw new AssertionError(m);}
    static class F {
        long t;int n;float x,y;boolean b;
        F(String s){String[] v=s.split(",");t=Long.parseLong(v[0]);n=Integer.parseInt(v[1]);x=Float.parseFloat(v[2]);y=Float.parseFloat(v[3]);b=v[4].equals("1");}
    }
    static void test(String path,boolean enhanced) throws Exception {
        List<F> fs=new ArrayList<>();int num=0;
        try(BufferedReader br=new BufferedReader(new FileReader(path))){
            String s;
            while((s=br.readLine())!=null){
                F f=new F(s);if(fs.isEmpty()&&f.n==0)continue;
                fs.add(f);
                if(f.n!=0)continue;
                DriftReplay r=new DriftReplay();VivoGesture g=new VivoGesture(r);
                long t=fs.get(0).t,first=t;boolean two=false;int preV=0,preH=0,preAbs=0;
                for(F a:fs){
                    for(long tick=t+12;tick<a.t&&tick<t+1300;tick+=12)g.tick(tick);
                    if(a.n==0){preV=r.v;preH=r.h;preAbs=r.av+r.ah;}
                    if(a.n==2)two=true;
                    g.frame(a.t,a.n,a.x,a.y,a.b);
                    t=a.t;
                }
                for(long tick=t+12;tick<=t+1200;tick+=12)g.tick(tick);
                ok(!r.left&&r.down==r.up,"button imbalance");
                if(two)ok(r.x==0&&r.y==0&&r.moveCount==0,"unexpected cursor movement at #"+num);
                System.out.printf(Locale.ROOT,"%s,%d,%s,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d%n",new File(path).getName(),num,two?"two":"one",t-first,r.x,r.y,r.moveCount,preV,preH,r.v-preV,r.h-preH,preAbs,r.av+r.ah,r.down,r.right);
                fs.clear();num++;
            }
        }
        if(enhanced) System.out.println("Tested "+num+" completed hardware gesture recordings");
    }
    static void cancelAndRejoin(){
        DriftReplay r=new DriftReplay();VivoGesture g=new VivoGesture(r);
        g.frame(0,2,500,500,false);
        for(int t=12;t<=144;t+=12)g.frame(t,2,500,500-t*1.4f,false);
        g.frame(156,1,700,400,false);
        g.frame(168,1,700,388,false);
        int prior=r.v;
        g.frame(180,2,505,490,false);
        ok(r.v==prior&&r.moveCount==0,"rejoining centroid jumps");
        for(int t=192;t<=312;t+=12)g.frame(t,2,505,490-(t-180)*1.4f,false);
        ok(r.v<prior&&r.moveCount==0,"rejoin scrolls");
        g.frame(324,0,0,0,false);
        int start=r.v;
        for(long t=336;t<=444;t+=12)g.tick(t);
        ok(r.v<start,"coast started");
        g.frame(450,1,400,400,false);
        int before=r.v;
        for(long t=462;t<1600;t+=12)g.tick(t);
        ok(r.v==before,"coast must cancel on new touch");
        g.reset();ok(!g.needsTick()&&!r.left,"reset");
        System.out.println("Repeat-swipe rejoin, no cursor leak, new-touch cancellation PASS");
    }
    public static void main(String[] args)throws Exception{
        boolean enhanced=args[0].equals("new");
        if(enhanced)cancelAndRejoin();
        System.out.println("trace,gesture,kind,ms,dx,dy,move_events,directV,directH,tailV,tailH,directAbs,totalAbs,leftDown,right");
        for(int i=1;i<args.length;i++) test(args[i],enhanced);
    }
}

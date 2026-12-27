import com.limelight.binding.input.vivopad.VivoGesture;
import java.io.*;
public class FlickReplay implements VivoGesture.Sink {
    int x,y,v,h,downs,ups,right,events; boolean left;
    public void move(int dx,int dy){x+=dx;y+=dy;}
    public void scroll(int vert,int horiz){if(left)throw new AssertionError("wheel during drag");v+=vert;h+=horiz;events++;}
    public void button(int b,boolean d){if(b==1){if(left==d)throw new AssertionError("duplicate left");left=d;if(d)downs++;else ups++;}else if(b==3&&d)right++;}
    static void ok(boolean b,String m){if(!b)throw new AssertionError(m);}
    static void frames(VivoGesture g,long t,int n,float x,float y){g.frame(t,n,x,y,false);}
    static int swipe(boolean fast,boolean horiz,boolean negative,boolean cancel){
        FlickReplay r=new FlickReplay();VivoGesture g=new VivoGesture(r);
        long t=0;int dt=fast?8:40;
        frames(g,0,2,200,200);
        for(int i=1;i<=25;i++){t=i*dt;float d=i*10*(negative?-1:1);frames(g,t,2,horiz?200+d:200,horiz?200:200+d);}
        int direct=horiz?r.h:r.v;
        frames(g,t+=10,1,200,200);frames(g,t+=10,0,0,0);
        for(long e=12;e<=800;e+=12){
            if(cancel&&e==48){frames(g,t+e,1,150,150);}
            g.tick(t+e);
        }
        int result=horiz?r.h:r.v,tail=result-direct;
        ok(r.x==0&&r.y==0,"scroll cursor frozen");
        ok((horiz?r.v:r.h)==0,"axis lock");
        ok(negative?(horiz?result>0:result<0):(horiz?result<0:result>0),"direction");
        if(fast)ok(Math.abs(tail)>120,"fast flick tail");else ok(tail==0,"slow scroll no tail");
        int stopped=result;g.reset();g.tick(t+1500);
        ok(stopped==(horiz?r.h:r.v),"reset cancels");
        System.out.printf("%s %s %s direct=%d tail=%d total=%d%n",fast?"FAST":"slow",horiz?"H":"V",cancel?"cancel":"full",direct,tail,result);
        return Math.abs(tail);
    }
    public static void main(String[] args)throws Exception{
        FlickReplay r=new FlickReplay();VivoGesture g=new VivoGesture(r);
        frames(g,0,1,300,300);frames(g,12,1,302,309);frames(g,23,2,303,290);frames(g,35,2,303,310);
        ok(r.x==0&&r.y==0&&r.v!=0,"staggered contact guard");frames(g,50,0,0,0);g.reset();
        r=new FlickReplay();g=new VivoGesture(r);
        frames(g,0,1,300,300);frames(g,10,1,302,310);g.tick(46);
        ok(r.y>0,"genuine single motion eventually emitted");frames(g,65,1,303,330);frames(g,80,2,305,290);
        ok(r.x==0&&r.y==0,"short late second finger cancels preview");frames(g,95,2,305,310);frames(g,110,0,0,0);g.reset();
        r=new FlickReplay();g=new VivoGesture(r);
        frames(g,0,1,300,300);frames(g,10,1,320,339);g.tick(46);int x=r.x,y=r.y;
        frames(g,500,2,320,340);ok(r.x==x&&r.y==y,"established single movement not undone");g.reset();
        int full=swipe(true,false,false,false), canceled=swipe(true,false,false,true);ok(canceled<full,"touch stops flick");
        swipe(false,false,false,false);swipe(true,true,false,false);swipe(true,true,true,false);
        System.out.println("Synthetic guard/flick/cancel tests PASS");
        for(String path:args){
            r=new FlickReplay();g=new VivoGesture(r);
            long t=0;int n=0;int x0=0,y0=0;boolean scroll=false;int count=0,moved=0,max=0;
            try(BufferedReader br=new BufferedReader(new FileReader(path))){String s;while((s=br.readLine())!=null){
                if(s.equals("C")){g.reset();n=0;continue;}
                if(!s.startsWith("F "))continue;
                String[] f=s.split(" ");long next=Long.parseLong(f[1]);int nn=Integer.parseInt(f[2]);
                if(n==0&&nn>0){x0=r.x;y0=r.y;scroll=false;}
                if(nn==2)scroll=true;
                // Simulate 12 ms controller timer between kernel samples.
                for(long tick=t+12;tick<next&&tick<=t+800;tick+=12)g.tick(tick);
                g.frame(next,nn,Float.parseFloat(f[4])/2560*1000,(1-Float.parseFloat(f[3])/1536)*600,f[5].equals("1"));
                if(n>0&&nn==0&&scroll){int drift=Math.abs(r.x-x0)+Math.abs(r.y-y0);count++;if(drift>0)moved++;max=Math.max(max,drift);}
                t=next;n=nn;
            }}
            g.reset();ok(!r.left&&r.downs==r.ups,"balanced buttons");
            System.out.printf("Real raw replay: scroll gestures=%d nonzero net drift=%d max=%d%n",count,moved,max);
            ok(count>0&&moved==0,"real scroll transitions net zero");
        }
    }
}

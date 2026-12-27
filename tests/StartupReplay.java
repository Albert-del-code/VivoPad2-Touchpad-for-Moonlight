import com.limelight.binding.input.vivopad.VivoGesture;
import java.io.*;
import java.util.*;
/** Uses captured kernel timestamps, not real streaming or visual latency. */
public class StartupReplay implements VivoGesture.Sink{
 long now, onset=-1, first=-1, notch=-1;
 int total, firstAmount, wheelCount, leftDown,leftUp,right;
 boolean held;
 public void move(int x,int y){}
 public void scroll(int v,int h){
    if(held)throw new AssertionError("scroll while held");
    int d=v!=0?v:h;
    if(first<0){first=now-onset;firstAmount=d;}
    total+=d;wheelCount++;
    if(notch<0&&Math.abs(total)>=120)notch=now-onset;
 }
 public void button(int b,boolean down){
    if(b==1){if(held==down)throw new AssertionError("duplicate press");held=down;if(down)leftDown++;else leftUp++;}
    if(b==3&&down)right++;
 }
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static void swipe(long dt,boolean horizontal,boolean negative,boolean newer){
    StartupReplay r=new StartupReplay();VivoGesture g=new VivoGesture(r);r.onset=0;
    g.frame(0,2,300,300,false);
    for(int i=1;i<=30;i++){
       r.now=i*dt;float d=i*6f*(negative?-1f:1f);
       g.frame(r.now,2,horizontal?300+d:300,horizontal?300:300+d,false);
    }
    int count=r.wheelCount;
    g.frame(r.now+20,0,0,0,false);g.frame(r.now+500,0,0,0,false);
    check(count==r.wheelCount&&r.leftDown==0&&r.right==0,"wheel release");
    check((horizontal?(negative?1:-1):(negative?-1:1))*r.total>0,"direction");
    if(newer)check(Math.abs(r.firstAmount)>=120&&r.first==r.notch,"first complete wheel tick");
    System.out.println("Synthetic dt "+dt+" ms "+(horizontal?"H":"V")+" "+(negative?"reverse":"forward")+": first="+r.first+"ms first120="+r.notch+"ms total="+r.total);
 }
 public static void main(String[] a)throws Exception{
   boolean newer=a[0].equals("new");
   swipe(50,false,false,newer);swipe(8,false,false,newer);swipe(8,true,false,newer);swipe(8,true,true,newer);
   // V2.3 must preserve two-finger taps throughout the original travel tolerance.
   StartupReplay tap=new StartupReplay();VivoGesture g=new VivoGesture(tap);tap.onset=0;
   g.frame(0,2,100,100,false);tap.now=16;g.frame(16,2,102,105,false);g.frame(40,1,100,100,false);g.frame(70,0,0,0,false);
   check(tap.right==1&&tap.leftDown==0,"right tap preserved");
   if(newer)check(tap.wheelCount==0,"right tap does not scroll");
   for(int i=1;i<a.length;i++){
      StartupReplay r=new StartupReplay();g=new VivoGesture(r);
      try(BufferedReader br=new BufferedReader(new FileReader(a[i]))){String s;
        while((s=br.readLine())!=null){
          String[] v=s.split(",");r.now=Long.parseLong(v[0]);int n=Integer.parseInt(v[1]);
          if(n==2&&r.onset<0)r.onset=r.now;
          g.frame(r.now,n,Float.parseFloat(v[2]),Float.parseFloat(v[3]),v[4].equals("1"));
        }
      }
      g.reset();check(!r.held&&r.leftDown==r.leftUp,"button balance");
      if(newer&&r.wheelCount>0)check(Math.abs(r.firstAmount)>=120&&r.first==r.notch,"replay first tick");
      System.out.printf("%s first=%dms first120=%dms firstDelta=%d total=%d events=%d%n",new File(a[i]).getName(),r.first,r.notch,r.firstAmount,r.total,r.wheelCount);
   }
 }
}

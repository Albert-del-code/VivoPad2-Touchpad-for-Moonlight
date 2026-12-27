import java.io.*;
import java.util.*;
import com.limelight.binding.input.vivopad.VivoGesture;
public class Replay implements VivoGesture.Sink {
 int moves,scrolls,downs,ups,rightDown,dragMoves,totalWheel;boolean held;
 public void move(int x,int y){moves++;if(held)dragMoves++;}
 public void scroll(int v,int h){scrolls++;totalWheel+=Math.abs(v)+Math.abs(h);if(held)throw new AssertionError("scroll while left held");}
 public void button(int b,boolean down){if(b==1){if(held==down)throw new AssertionError("duplicate left");held=down;if(down)downs++;else ups++;}if(b==3&&down)rightDown++;}
 static void require(boolean b,String s){if(!b)throw new AssertionError(s);}
 static void unit(){
  Replay r=new Replay();VivoGesture g=new VivoGesture(r);
  g.frame(0,1,100,100,false);g.frame(70,0,0,0,false);g.frame(150,1,101,101,false);
  g.frame(160,1,108,109,false);g.frame(190,1,150,130,false);g.frame(220,0,0,0,false);
  require(r.downs==2&&r.ups==2&&r.dragMoves>=2,"double tap drag");
  g.reset();r=new Replay();g=new VivoGesture(r);
  g.frame(0,1,100,100,false);g.frame(10,1,110,120,true);g.frame(20,1,140,160,true);g.frame(30,1,145,165,false);g.frame(50,0,0,0,false);
  require(r.downs==1&&r.ups==1&&r.dragMoves==2,"physical drag");
  g.reset();r=new Replay();g=new VivoGesture(r);
  g.frame(0,1,100,100,false);g.frame(10,2,120,100,false);g.frame(20,2,120,130,false);g.frame(30,1,130,130,false);g.frame(40,1,900,500,false);g.frame(50,0,0,0,false);
  require(r.downs==0&&r.scrolls==1&&r.moves==0,"two-finger scroll and lift");
  g.reset();r=new Replay();g=new VivoGesture(r);
  g.frame(0,1,100,100,false);g.frame(10,2,140,100,false);g.frame(40,1,100,100,false);g.frame(60,0,0,0,false);
  require(r.rightDown==1&&r.downs==0,"two-finger tap");
  g.reset(); require(!r.held,"reset");
  System.out.println("unit cases PASS");
 }
 public static void main(String[] args)throws Exception{
  unit();
  for(int i=0;i<args.length;i++){
   Replay r=new Replay();VivoGesture g=new VivoGesture(r);
   try(BufferedReader br=new BufferedReader(new FileReader(args[i]))){
    String s;while((s=br.readLine())!=null){String[] v=s.split(",");g.frame(Long.parseLong(v[0]),Integer.parseInt(v[1]),Float.parseFloat(v[2]),Float.parseFloat(v[3]),v[4].equals("1"));}
   }
   g.reset();
   System.out.printf("%s moves=%d wheelPackets=%d wheelUnits=%d leftDown=%d leftUp=%d dragMoves=%d rightDown=%d%n",args[i],r.moves,r.scrolls,r.totalWheel,r.downs,r.ups,r.dragMoves,r.rightDown);
   require(!r.held&&r.downs==r.ups,"unbalanced buttons");
   if(i==0)require(r.moves>0&&r.downs>0&&r.scrolls==0,"single finger replay");
   if(i==1)require(r.scrolls>0&&r.downs==0,"two finger replay");
   if(i>=2)require(r.dragMoves>0&&r.scrolls==0,"drag replay");
  }
 }
}

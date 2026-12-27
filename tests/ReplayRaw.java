import java.io.*;
import com.limelight.binding.input.vivopad.VivoGesture;
public class ReplayRaw implements VivoGesture.Sink {
  int moves,drag,vertical,horizontal,downs,ups,right;
  boolean left;
  public void move(int x,int y){moves++;if(left)drag++;}
  public void scroll(int v,int h){if(left)throw new AssertionError("scroll while left held");vertical+=Math.abs(v);horizontal+=Math.abs(h);}
  public void button(int b,boolean d){if(b==1){if(left==d)throw new AssertionError("duplicate left");left=d;if(d)downs++;else ups++;}if(b==3&&d)right++;}
  public static void main(String[] a)throws Exception{
    for(int i=0;i<a.length;i++){
      ReplayRaw r=new ReplayRaw();VivoGesture g=new VivoGesture(r);
      try(BufferedReader br=new BufferedReader(new FileReader(a[i]))){String s;while((s=br.readLine())!=null){
        if(s.equals("C")){g.reset();continue;}String[] f=s.split(" ");if(!f[0].equals("F"))continue;
        g.frame(Long.parseLong(f[1]),Integer.parseInt(f[2]),Float.parseFloat(f[4])/2560*1000,(1-Float.parseFloat(f[3])/1536)*600,f[5].equals("1"));
      }}
      g.reset();
      if(r.left||r.downs!=r.ups)throw new AssertionError("button imbalance");
      if(i==0&&!(r.moves>0&&r.downs>0&&r.vertical==0&&r.horizontal==0))throw new AssertionError("one finger");
      if(i==1&&!(r.vertical>r.horizontal*3&&r.downs==0))throw new AssertionError("vertical scroll");
      if(i>=2&&!(r.drag>0&&r.vertical==0&&r.horizontal==0))throw new AssertionError("drag");
      System.out.printf("Trace %d: moves=%d dragMoves=%d wheelVertical=%d wheelHorizontal=%d leftDown=%d leftUp=%d rightClick=%d PASS%n",i+1,r.moves,r.drag,r.vertical,r.horizontal,r.downs,r.ups,r.right);
    }
  }
}

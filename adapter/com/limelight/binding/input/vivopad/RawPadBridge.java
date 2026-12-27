// SPDX-License-Identifier: GPL-3.0-or-later
package com.limelight.binding.input.vivopad;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.Surface;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

public final class RawPadBridge {
    private static final String TAG="VivoRawBridge";
    private static final int PORT=46482;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final VivoPadInput pad;
    private Session session;
    private boolean active;
    static File dir(Context c){return c.getExternalFilesDir(null);}
    static String read(File f)throws IOException{
        try(BufferedReader r=new BufferedReader(new InputStreamReader(new FileInputStream(f),StandardCharsets.US_ASCII))){
            return r.readLine();
        }
    }
    public static synchronized void prepare(Context c){
        try{
            File folder=dir(c);if(folder==null)throw new IOException("No app storage");
            File f=new File(folder,"vivopad-auth");
            if(f.isFile()){
                String s=read(f);if(s!=null&&s.matches("[0-9a-f]{64}"))return;
            }
            byte[] secret=new byte[32];new SecureRandom().nextBytes(secret);
            StringBuilder h=new StringBuilder();for(byte b:secret)h.append(String.format(java.util.Locale.US,"%02x",b&255));
            try(FileOutputStream out=new FileOutputStream(f)){out.write(h.toString().getBytes(StandardCharsets.US_ASCII));}
            Log.i(TAG,"Local authentication initialized");
        }catch(Exception e){Log.w(TAG,"Cannot prepare local reader authentication",e);}
    }
    RawPadBridge(VivoPadInput p){pad=p;}
    boolean active(){return active;}
    void start(Context context,View view,int speed){
        if(session!=null)return;
        prepare(context);
        File d=dir(context);if(d==null)return;
        Session s=new Session(d,view,speed);session=s;
        new Thread(s,"VivoPadRaw").start();
    }
    void stop(){
        Session s=session;session=null;
        if(s!=null)s.close();
        if(active){active=false;pad.resetNative();}
    }
    private void connection(Session s,boolean up){
        if(session!=s)return;
        if(up!=active){pad.resetNative();active=up;Log.i(TAG,up?"RAW CONNECTED: exact-device gestures enabled":"RAW DISCONNECTED: native mouse fallback");}
    }
    private final class Session implements Runnable {
        final File folder;final View view;final int speed;
        volatile boolean running=true;
        volatile Socket socket;
        Session(File f,View v,int s){folder=f;view=v;speed=s;}
        void close(){running=false;Socket sock=socket;if(sock!=null)try{sock.close();}catch(IOException ignored){}}
        int rotation(){
            try{
                String value=read(new File(folder,"vivopad-rotation"));
                if("90".equals(value))return Surface.ROTATION_90;
                if("270".equals(value))return Surface.ROTATION_270;
                if("0".equals(value))return Surface.ROTATION_0;
                if("180".equals(value))return Surface.ROTATION_180;
            }catch(IOException ignored){}
            return -1;
        }
        @Override public void run(){
            boolean reported=false;
            final int override=rotation();
            while(running){
                try(Socket sock=new Socket()){
                    socket=sock;
                    if(!running)return;
                    String token=read(new File(folder,"vivopad-auth"));
                    if(token==null||!token.matches("[0-9a-f]{64}"))throw new IOException("Invalid local authentication");
                    sock.connect(new InetSocketAddress("127.0.0.1",PORT),1000);
                    sock.setTcpNoDelay(true);sock.setSoTimeout(2500);
                    BufferedReader reader=new BufferedReader(new InputStreamReader(sock.getInputStream(),StandardCharsets.US_ASCII));
                    OutputStream out=sock.getOutputStream();out.write(("AUTH "+token+"\n").getBytes(StandardCharsets.US_ASCII));out.flush();
                    if(!("OK "+token).equals(reader.readLine()))throw new IOException("Local reader authentication failed");
                    String header=reader.readLine();if(header==null||!header.startsWith("D "))throw new IOException("Touchpad not available");
                    String[] d=header.split(" ");if(d.length!=5)throw new IOException("Bad device range");
                    final float minx=Float.parseFloat(d[1]),maxx=Float.parseFloat(d[2]),miny=Float.parseFloat(d[3]),maxy=Float.parseFloat(d[4]);
                    if(!(maxx>minx&&maxy>miny))throw new IOException("Invalid device range");
                    main.post(()->connection(this,true));reported=false;
                    String line;
                    while(running&&(line=reader.readLine())!=null){
                        if(line.equals("C")){
                            main.post(()->{if(session==this&&active)pad.resetNative();});
                            continue;
                        }
                        if(!line.startsWith("F "))continue;
                        String[] f=line.split(" ");if(f.length!=6)throw new IOException("Bad frame");
                        final long t=Long.parseLong(f[1]);final int n=Integer.parseInt(f[2]);
                        final float x=(Float.parseFloat(f[3])-minx)/(maxx-minx),y=(Float.parseFloat(f[4])-miny)/(maxy-miny);
                        final boolean physical=f[5].equals("1");
                        if(n<0||n>32||!Float.isFinite(x)||!Float.isFinite(y))throw new IOException("Invalid frame");
                        main.post(()->{
                            if(session!=this||!active)return;
                            if(!view.hasWindowFocus()){pad.resetNative();return;}
                            int r=override>=0?override:(view.getDisplay()==null?Surface.ROTATION_90:view.getDisplay().getRotation());
                            if(override<0&&view.getWidth()>view.getHeight()&&(r==Surface.ROTATION_0||r==Surface.ROTATION_180))r=Surface.ROTATION_90;
                            float px,py;
                            switch(r){
                                case Surface.ROTATION_270:px=1-y;py=x;break;
                                case Surface.ROTATION_180:px=1-x;py=1-y;break;
                                case Surface.ROTATION_0:px=x;py=y;break;
                                default:px=y;py=1-x;break;
                            }
                            pad.rawPacket(t,n,px*1000,py*600,physical,speed);
                        });
                    }
                }catch(Exception e){
                    if(running&&!reported){Log.i(TAG,"Waiting for local shell reader: "+e.getClass().getSimpleName()+" "+e.getMessage());reported=true;}
                }finally{socket=null;main.post(()->connection(this,false));}
                if(running)try{Thread.sleep(800);}catch(InterruptedException ignored){}
            }
        }
    }
}

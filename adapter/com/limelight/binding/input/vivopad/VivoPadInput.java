/*
 * Vivo Smart Keyboard 2 Android adapter for Moonlight.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.limelight.binding.input.vivopad;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.content.Context;
import android.util.Log;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import com.limelight.nvstream.NvConnection;

public final class VivoPadInput {
    private static final String TAG="VivoPadTrace";
    private final NvConnection conn;
    private final VivoGesture raw;
    private final RawPadBridge bridge;
    private final Handler gestureHandler=new Handler(Looper.getMainLooper());
    private View rawStream;
    private long lastRawTime,lastRawArrival;
    private boolean tickScheduled;
    private final Runnable gestureTick=new Runnable(){
        @Override public void run(){
            tickScheduled=false;
            if(!bridge.active()||rawStream==null||!rawStream.hasWindowFocus()){raw.reset();return;}
            raw.tick(lastRawTime+Math.max(0,SystemClock.uptimeMillis()-lastRawArrival));
            scheduleGestureTick();
        }
    };
    private void scheduleGestureTick(){
        if(raw.needsTick()&&!tickScheduled){tickScheduled=true;gestureHandler.postDelayed(gestureTick,12);}
        else if(!raw.needsTick()&&tickScheduled){gestureHandler.removeCallbacks(gestureTick);tickScheduled=false;}
    }
    private boolean hoverAnchored;
    private float hoverX,hoverY;
    private int mouseButtons;
    private boolean syntheticDown, rawMode, classifiedMode;
    private float wheelX,wheelY;
    private final int[] screenPos=new int[2];
    public VivoPadInput(NvConnection conn) {
        this.conn=conn;
        raw=new VivoGesture(new VivoGesture.Sink(){
            public void move(int x,int y){conn.sendMouseMove(clamp(x),clamp(y));}
            public void scroll(int v,int h){sendScroll(v,h);}
            public void button(int b,boolean down){sendButton(b,down);}
        });
        bridge=new RawPadBridge(this);
        Log.i(TAG,"Vivo Smart Keyboard 2 adapter v2.6 initialized");
    }
    // USB/Bluetooth VID and PID captured from Android InputReader.
    public static boolean isDevice(InputDevice d){
        return d!=null && d.getVendorId()==0x245a && d.getProductId()==0x8276;
    }
    public static boolean isPadMotion(MotionEvent e){
        if(!isDevice(e.getDevice()))return false;
        int s=e.getSource();
        return (s&InputDevice.SOURCE_CLASS_POINTER)!=0 || (s&InputDevice.SOURCE_CLASS_POSITION)!=0 ||
               s==InputDevice.SOURCE_MOUSE_RELATIVE;
    }
    public static boolean captureCandidate(InputDevice d) {
        if(!isDevice(d))return false;
        if(!d.supportsSource(InputDevice.SOURCE_MOUSE) && !d.supportsSource(InputDevice.SOURCE_TOUCHPAD)
                && !d.supportsSource(InputDevice.SOURCE_TOUCHSCREEN) && !d.supportsSource(InputDevice.SOURCE_MOUSE_RELATIVE))return false;
        Log.i(TAG,"Vivo capture candidate recognized, sources=0x"+Integer.toHexString(d.getSources()));
        return true;
    }
    private static short clamp(int n){return (short)Math.max(-32767,Math.min(32767,n));}
    private void sendButton(int b,boolean down){if(down)conn.sendMouseButtonDown((byte)b);else conn.sendMouseButtonUp((byte)b);}
    private void sendScroll(int v,int h){if(v!=0)conn.sendMouseHighResScroll(clamp(v));if(h!=0)conn.sendMouseHighResHScroll(clamp(h));}
    private void wheel(float v,float h) {
        if(!Float.isFinite(v)||!Float.isFinite(h))return;
        wheelY+=v;wheelX+=h;int a=Math.round(wheelY),b=Math.round(wheelX);wheelY-=a;wheelX-=b;sendScroll(a,b);
    }
    private void mouseButtons(int next) {
        int delta=mouseButtons ^ next;
        if((delta&MotionEvent.BUTTON_PRIMARY)!=0)sendButton(1,(next&MotionEvent.BUTTON_PRIMARY)!=0);
        if((delta&MotionEvent.BUTTON_SECONDARY)!=0)sendButton(3,(next&MotionEvent.BUTTON_SECONDARY)!=0);
        if((delta&MotionEvent.BUTTON_TERTIARY)!=0)sendButton(2,(next&MotionEvent.BUTTON_TERTIARY)!=0);
        mouseButtons=next;
    }
    public void startRaw(Context c,View stream,int speed){if(stream!=null){rawStream=stream;bridge.start(c,stream,speed);}}
    public void rawPacket(long t,int n,float x,float y,boolean physical,int speed){
        raw.setEnhanced(true);raw.setSpeed(speed);lastRawTime=t;lastRawArrival=SystemClock.uptimeMillis();
        raw.frame(t,n,x,y,physical);scheduleGestureTick();
    }
    public void reset(){bridge.stop();resetNative();rawStream=null;}
    void resetNative(){
        gestureHandler.removeCallbacks(gestureTick);tickScheduled=false;hoverAnchored=false;raw.reset();mouseButtons(0);rawMode=classifiedMode=syntheticDown=false;wheelX=wheelY=0;
    }
    private static float sumAxis(MotionEvent e,int axis) {
        float f=e.getAxisValue(axis);for(int i=0;i<e.getHistorySize();i++)f+=e.getHistoricalAxisValue(axis,i);return f;
    }
    private static float norm(float p,InputDevice.MotionRange range,float width) {
        if(range!=null && range.getRange()>1)return (p-range.getMin())*width/range.getRange();
        return p; // unknown geometry: preserve reported coordinates
    }
    private static InputDevice.MotionRange range(InputDevice dev,int axis,int source) {
        if(dev==null)return null;
        InputDevice.MotionRange r=dev.getMotionRange(axis,source);return r!=null?r:dev.getMotionRange(axis);
    }
    private void rawFrame(MotionEvent e,int excluded,int history,int n,long t,boolean physical) {
        if(n==0){raw.frame(t,0,0,0,false);return;}
        float x=0,y=0;
        for(int i=0;i<e.getPointerCount();i++){
            if(i==excluded)continue;
            x+=history<0?e.getX(i):e.getHistoricalX(i,history);
            y+=history<0?e.getY(i):e.getHistoricalY(i,history);
        }
        InputDevice d=e.getDevice();
        x=norm(x/n,range(d,MotionEvent.AXIS_X,e.getSource()),1000);
        y=norm(y/n,range(d,MotionEvent.AXIS_Y,e.getSource()),600);
        raw.frame(t,n,x,y,physical);
    }
    private void position(View origin,MotionEvent e,View stream) {
        if(stream==null||stream.getWidth()<=0||stream.getHeight()<=0)return;
        float x,y;
        if(origin==stream){x=e.getX();y=e.getY();}
        else{stream.getLocationOnScreen(screenPos);x=e.getRawX()-screenPos[0];y=e.getRawY()-screenPos[1];}
        int w=Math.min(32767,stream.getWidth()),h=Math.min(32767,stream.getHeight());
        conn.sendMousePosition((short)Math.max(0,Math.min(w-1,Math.round(x))),
            (short)Math.max(0,Math.min(h-1,Math.round(y))),(short)w,(short)h);
    }
    public boolean handle(View origin,MotionEvent e,View stream,int speed) {
        if(!isPadMotion(e))return false;
        if(bridge.active())return true;
        raw.setEnhanced(false);
        int a=e.getActionMasked(),s=e.getSource(),n=e.getPointerCount();
        int cls=Build.VERSION.SDK_INT>=29?e.getClassification():0;
        int tool=n>0?e.getToolType(0):0;
        if(a==MotionEvent.ACTION_CANCEL){resetNative();return true;}
        if(a==MotionEvent.ACTION_SCROLL){
            raw.reset();mouseButtons(0);syntheticDown=false;rawMode=false;
            float v=sumAxis(e,MotionEvent.AXIS_VSCROLL),h=sumAxis(e,MotionEvent.AXIS_HSCROLL);
            if(v!=0||h!=0)wheel(v*120,h*120);
            else if(Build.VERSION.SDK_INT>=34)wheel(sumAxis(e,MotionEvent.AXIS_GESTURE_SCROLL_Y_DISTANCE)*-2,
                sumAxis(e,MotionEvent.AXIS_GESTURE_SCROLL_X_DISTANCE)*2);
            return true;
        }
        // Android 14+ may supply a gesture classification plus scroll distance rather than finger coordinates.
        if(Build.VERSION.SDK_INT>=34 && cls==MotionEvent.CLASSIFICATION_TWO_FINGER_SWIPE){
            raw.reset();rawMode=false;mouseButtons(0);syntheticDown=false;classifiedMode=true;
            float y=sumAxis(e,MotionEvent.AXIS_GESTURE_SCROLL_Y_DISTANCE),x=sumAxis(e,MotionEvent.AXIS_GESTURE_SCROLL_X_DISTANCE);
            if(x!=0||y!=0)wheel(-y*2,x*2);
            else {
                float oy=sumAxis(e,MotionEvent.AXIS_GESTURE_Y_OFFSET),ox=sumAxis(e,MotionEvent.AXIS_GESTURE_X_OFFSET);
                if(oy!=0||ox!=0)wheel(oy*1200,-ox*2000);
            }
            return true;
        }
        if(classifiedMode){
            if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_HOVER_EXIT){classifiedMode=false;return true;}
            if(a==MotionEvent.ACTION_MOVE)return true;
            classifiedMode=false;
        }
        boolean rawEvent=s==InputDevice.SOURCE_TOUCHPAD || n>1 ||
            (tool==MotionEvent.TOOL_TYPE_FINGER && s!=InputDevice.SOURCE_MOUSE_RELATIVE) ||
            (rawMode && a!=MotionEvent.ACTION_HOVER_MOVE&&a!=MotionEvent.ACTION_HOVER_ENTER);
        if(rawEvent && a!=MotionEvent.ACTION_HOVER_MOVE&&a!=MotionEvent.ACTION_HOVER_ENTER&&a!=MotionEvent.ACTION_HOVER_EXIT){
            if(!rawMode){mouseButtons(0);syntheticDown=false;rawMode=true;}
            raw.setSpeed(speed);
            boolean physical=(e.getButtonState()&MotionEvent.BUTTON_PRIMARY)!=0;
            if(a==MotionEvent.ACTION_UP){rawFrame(e,-1,-1,0,e.getEventTime(),false);rawMode=false;return true;}
            if(a==MotionEvent.ACTION_POINTER_UP){rawFrame(e,e.getActionIndex(),-1,n-1,e.getEventTime(),physical);return true;}
            if(a==MotionEvent.ACTION_MOVE){
                for(int i=0;i<e.getHistorySize();i++)rawFrame(e,-1,i,n,e.getHistoricalEventTime(i),physical);
            }
            rawFrame(e,-1,-1,n,e.getEventTime(),physical);return true;
        }
        if(rawMode){raw.reset();rawMode=false;}
        // If OriginOS already supplies a processed mouse event, preserve its normal buttons and positioning.
        if(a==MotionEvent.ACTION_HOVER_EXIT){hoverAnchored=false;mouseButtons(0);syntheticDown=false;return true;}
        if(s!=InputDevice.SOURCE_MOUSE_RELATIVE && tool==MotionEvent.TOOL_TYPE_FINGER &&
           (a==MotionEvent.ACTION_HOVER_ENTER || a==MotionEvent.ACTION_HOVER_MOVE)){
            float x=e.getX(),y=e.getY();
            if(hoverAnchored&&a==MotionEvent.ACTION_HOVER_MOVE){
                int dx=Math.round(x-hoverX),dy=Math.round(y-hoverY);
                if(dx!=0||dy!=0)conn.sendMouseMove(clamp(dx),clamp(dy));
            }
            hoverAnchored=true;hoverX=x;hoverY=y;mouseButtons(e.getButtonState());return true;
        }
        if(a==MotionEvent.ACTION_MOVE||a==MotionEvent.ACTION_HOVER_MOVE||a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_BUTTON_PRESS||a==MotionEvent.ACTION_UP){
            if(s==InputDevice.SOURCE_MOUSE_RELATIVE){
                if(a==MotionEvent.ACTION_MOVE||a==MotionEvent.ACTION_HOVER_MOVE){
                    int dx=Math.round(sumAxis(e,MotionEvent.AXIS_X)),dy=Math.round(sumAxis(e,MotionEvent.AXIS_Y));
                    if(dx!=0||dy!=0)conn.sendMouseMove(clamp(dx),clamp(dy));
                }
            }else position(origin,e,stream);
        }
        int buttons=e.getButtonState();
        if(a==MotionEvent.ACTION_DOWN && buttons==0)syntheticDown=true;
        if(a==MotionEvent.ACTION_UP || a==MotionEvent.ACTION_BUTTON_RELEASE)syntheticDown=false;
        if(syntheticDown)buttons|=MotionEvent.BUTTON_PRIMARY;
        if(a==MotionEvent.ACTION_UP)buttons&=~MotionEvent.BUTTON_PRIMARY;
        mouseButtons(buttons);return true;
    }
}

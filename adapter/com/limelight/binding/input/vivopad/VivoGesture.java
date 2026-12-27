/*
 * Vivo Smart Keyboard 2 gesture adaptation for Moonlight.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.limelight.binding.input.vivopad;

/** Device-independent state machine. Input: one frame of normalized finger positions. */
public final class VivoGesture {
    public interface Sink {
        void move(int x, int y);
        void scroll(int vertical, int horizontal);
        void button(int button, boolean down);
    }
    private final Sink sink;
    private int state; // 0 idle, 1 cursor, 2 scroll, 3 ignore until all fingers leave
    private int previousCount, axis;
    // Velocities use normalized touchpad coordinates per millisecond.
    // At slow speeds preserve V2.0's 2 wheel units / touchpad unit.
    // At fast speeds smoothly increase to at most 6x the V2.0 gain.
    private static final float SCROLL_BASE=2f, SCROLL_MAX_MULTIPLIER=6.0f;
    private long scrollTime;
    // Keep one-finger preview briefly pending while a second finger can join.
    private static final long CURSOR_GUARD_MS=34, PREVIEW_MAX_MS=260;
    private long firstMove=-1;
    private int pendingX,pendingY,previewX,previewY;
    private boolean cursorStarted, enhanced=true;
    // A fast deliberate flick adds a bounded, decaying tail; a new contact stops it.
    private static final long FLING_MAX_MS=1050;
    private static final float FLING_TAU_MS=300f, FLING_START_SPEED=.55f;
    private long flingStart,flingLast;
    private float flingRate,flingFraction,signedVelocityX,signedVelocityY;
    private int flingAxis;
    public void setEnhanced(boolean enabled){if(enhanced!=enabled){reset();enhanced=enabled;}}
    private void clearPreview(){firstMove=-1;pendingX=pendingY=previewX=previewY=0;cursorStarted=false;}
    private void flushPreview(){if(pendingX!=0||pendingY!=0){sink.move(pendingX,pendingY);previewX+=pendingX;previewY+=pendingY;}pendingX=pendingY=0;cursorStarted=true;}
    private void stopFling(){flingRate=flingFraction=0;flingAxis=0;}
    public boolean needsTick(){return enhanced&&((state==1&&!cursorStarted&&firstMove>=0)||flingAxis!=0);}
    public void tick(long t){
        if(!enhanced)return;
        if(state==1&&!cursorStarted&&firstMove>=0&&t-firstMove>=CURSOR_GUARD_MS)flushPreview();
        if(flingAxis==0)return;
        long elapsed=t-flingLast;
        if(elapsed<=0)return;
        long end=Math.min(t,flingStart+FLING_MAX_MS);
        long dt=end-flingLast;
        if(dt<=0){stopFling();return;}
        // Integrate exponential decay without accumulating an unbounded queue.
        float decay=(float)Math.exp(-dt/FLING_TAU_MS);
        flingFraction+=flingRate*FLING_TAU_MS*(1f-decay);
        flingRate*=decay;flingLast=end;
        int units=Math.round(flingFraction);flingFraction-=units;
        if(units!=0){if(flingAxis==1)sink.scroll(units,0);else sink.scroll(0,units);}
        if(end>=flingStart+FLING_MAX_MS||Math.abs(flingRate)<.12f)stopFling();
    }
    // Share the velocity transfer curve for the direct motion and the coast.
    // Slow movement keeps the original gain; deliberate flicks accelerate.
    private static float scrollGain(float velocity) {
        float r=Math.max(0f,Math.min(1f,(velocity-.22f)/1.23f));
        return 1f+(SCROLL_MAX_MULTIPLIER-1f)*r*r*(3f-2f*r);
    }
    private void startFling(long t){
        // A remaining contact after two fingers leave must never move the pointer.
        // The recorded lift often takes 40–165 ms; carry the last two-finger
        // velocity across a short staggered lift, but decay it if release is delayed.
        long gap=t-scrollTime;
        if(!enhanced||!scrollStarted||physicalUsed||axis==0||gap>180||gap<0)return;
        float vel=axis==1?signedVelocityY:-signedVelocityX;
        float age=(float)Math.exp(-Math.max(0,gap-30)/140f);
        float v=Math.abs(vel)*age;
        if(v<FLING_START_SPEED)return;
        flingAxis=axis;flingStart=flingLast=t;
        flingRate=Math.copySign(Math.min(22f,v*SCROLL_BASE*scrollGain(v)*1.05f),vel);
        flingFraction=0;
    }
    private boolean scrollStarted;
    private static final int FIRST_WHEEL_TICK=120;
    private float scrollVelocityX,scrollVelocityY;
    private float sx,sy,lx,ly,travel,rx,ry,wx,wy;
    private long start,lastTap=-10000;
    private float lastTapX,lastTapY;
    private boolean left,physicalUsed,secondTap,scrollTap;
    private float speed=1.6f;
    public VivoGesture(Sink sink) { this.sink=sink; }
    public void setSpeed(int percent) { speed=Math.max(.20f,Math.min(6f,percent*.04f)); }
    private void left(boolean down) { if(left!=down){left=down;sink.button(1,down);} }
    private void click(int button) { sink.button(button,true);sink.button(button,false); }
    public boolean active() { return state!=0 || left; }
    public void reset() { stopFling();clearPreview();left(false);state=previousCount=axis=0;rx=ry=wx=wy=0;lastTap=-10000;physicalUsed=secondTap=scrollTap=false; }
    private void begin(long t,int n,float x,float y) {
        state=n==1?1:n==2?2:3;clearPreview();
        sx=lx=x;sy=ly=y;travel=0;start=t;rx=ry=wx=wy=0;axis=0;
        scrollTime=t;scrollVelocityX=scrollVelocityY=signedVelocityX=signedVelocityY=0;scrollStarted=false;
        physicalUsed=false;
        secondTap=state==1 && t-lastTap>=0 && t-lastTap<=350 && Math.hypot(x-lastTapX,y-lastTapY)<=115;
        scrollTap=state==2;
        if(state!=1)lastTap=-10000;
    }
    /** Called for each coherent sample; n==0 means all fingers up. */
    public void frame(long t,int n,float x,float y,boolean physical) {
        if(n<0||!Float.isFinite(x)||!Float.isFinite(y)){reset();return;}
        if(n==0) {
            if(state==0)return; // extra idle frames must not restart or cancel inertia
            if(state==1&&!cursorStarted&&firstMove>=0)flushPreview();
            if(state==2)startFling(t);
            boolean wasLeft=left;
            left(false);
            if(state==1&&!physicalUsed&&!wasLeft&&travel<=12&&t-start<=230&&t>=start){
                click(1);lastTap=t;lastTapX=lx;lastTapY=ly;
            }else if(state==2&&scrollTap&&!physicalUsed&&travel<=12&&t-start<=250&&t>=start){
                click(3);lastTap=-10000;
            }else if(state!=0){lastTap=-10000;}
            state=previousCount=axis=0;rx=ry=wx=wy=0;physicalUsed=secondTap=scrollTap=false;clearPreview();
            return;
        }
        stopFling();
        if(state==0){begin(t,n,x,y);previousCount=n;if(n==1&&physical){physicalUsed=true;left(true);}return;}
        // Once a multi-finger gesture ends, do not move the cursor or tap with the remaining contact.
        if(n!=previousCount) {
            if(state==1&&n==2){
                // If a second finger joins promptly, cancel the initial single-finger preview.
                // Do not undo an established drag, tap-drag, or deliberate long cursor move.
                if(enhanced&&!left&&!physicalUsed&&!secondTap&&firstMove>=0&&t-firstMove<=PREVIEW_MAX_MS&&travel<=125
                    &&(previewX!=0||previewY!=0))sink.move(-previewX,-previewY);
                clearPreview();
                left(false);begin(t,2,x,y);physicalUsed=physical;scrollTap=!physical;
            }else if(state==2&&n==1){
                // Keep the two-finger tap candidate until the last finger lifts, without moving.
                previousCount=n;return;
            }else if(state==2&&previousCount==1&&n==2){
                // Rejoin during repeated swipes without lifting both fingers.
                // Re-anchor the centroid: the remaining finger is not a mouse move
                // and the second finger's arrival must not become a scroll jump.
                sx=lx=x;sy=ly=y;travel=0;wx=wy=0;axis=0;scrollTime=t;
                scrollVelocityX=scrollVelocityY=signedVelocityX=signedVelocityY=0;
                scrollTap=false;
                if(physical)physicalUsed=true;
            }else {
                left(false);state=3;scrollTap=false;lastTap=-10000;
            }
            previousCount=n;return;
        }
        if(state==3)return;
        if(state==2&&n!=2){if(physical){scrollTap=false;physicalUsed=true;}return;}
        float dx=x-lx,dy=y-ly;
        lx=x;ly=y;
        travel=Math.max(travel,(float)Math.hypot(x-sx,y-sy));
        if(state==1) {
            if(physical){if(!cursorStarted&&firstMove>=0)flushPreview();physicalUsed=true;left(true);}
            else if(physicalUsed && left)left(false);
            if(secondTap && !physicalUsed && !left && travel>=4){left(true);lastTap=-10000;}
            rx+=dx*speed;ry+=dy*speed;
            int ix=Math.round(rx),iy=Math.round(ry);rx-=ix;ry-=iy;
            if(ix!=0||iy!=0){
                if(!enhanced||left||physicalUsed||secondTap){
                    if(firstMove>=0&&!cursorStarted)flushPreview();
                    sink.move(ix,iy);
                }else{
                    if(firstMove<0)firstMove=t;
                    if(!cursorStarted){
                        pendingX+=ix;pendingY+=iy;
                        if(t-firstMove>=CURSOR_GUARD_MS)flushPreview();
                    }else{
                        sink.move(ix,iy);previewX+=ix;previewY+=iy;
                    }
                }
            }
        }else if(state==2){
            if(physical){physicalUsed=true;scrollTap=false;return;}
            if(travel>12)scrollTap=false;
            long gap=t-scrollTime;
            float dt=Math.max(4f,(float)gap);
            // Reset velocity after a pause rather than treating a new movement as a flick.
            if(gap>120||gap<0){scrollVelocityX=scrollVelocityY=signedVelocityX=signedVelocityY=0;}
            // Exponential smoothing with a short response time (~18 ms). Signed velocity is used for a bounded flick tail.
            // Duplicate timestamps use a bounded dt.
            float alpha=1f-(float)Math.exp(-dt/18f);
            scrollVelocityX += alpha*(Math.abs(dx)/dt-scrollVelocityX);
            scrollVelocityY += alpha*(Math.abs(dy)/dt-scrollVelocityY);
            signedVelocityX+=alpha*(dx/dt-signedVelocityX);
            signedVelocityY+=alpha*(dy/dt-signedVelocityY);
            scrollTime=t;
            boolean locking=axis==0;
            if(locking){
                // Preserve the exact V2.0 axis lock / initial two-finger tap tolerance.
                wx+=dx*SCROLL_BASE;wy+=dy*SCROLL_BASE;
                if(Math.max(Math.abs(wx),Math.abs(wy))<6)return;
                axis=Math.abs(wy)>=Math.abs(wx)?1:2;
            }
            float velocity=axis==1?scrollVelocityY:scrollVelocityX;
            // Smoothstep prevents a sudden jump at the acceleration threshold.
            float gain=travel>12?scrollGain(velocity):1f;
            if(axis==1){
                if(locking)wy*=gain;else wy+=dy*SCROLL_BASE*gain;
                // A two-finger tap stays a tap within the original 12-unit tolerance.
                // Buffer initial motion; once scroll intent is clear, emit a complete
                // Windows wheel detent rather than waiting for sub-detents to sum to 120.
                wx=0;
                if(!scrollStarted&&travel<=12)return;
                int amount=Math.round(wy);wy-=amount;
                if(amount!=0){
                    if(!scrollStarted){scrollStarted=true;amount=amount>0?Math.max(FIRST_WHEEL_TICK,amount):Math.min(-FIRST_WHEEL_TICK,amount);}
                    sink.scroll(amount,0);
                }
            }else{
                if(locking)wx*=gain;else wx+=dx*SCROLL_BASE*gain;
                wy=0;
                if(!scrollStarted&&travel<=12)return;
                int amount=Math.round(-wx);wx+=amount;
                if(amount!=0){
                    if(!scrollStarted){scrollStarted=true;amount=amount>0?Math.max(FIRST_WHEEL_TICK,amount):Math.min(-FIRST_WHEEL_TICK,amount);}
                    sink.scroll(0,amount);
                }
            }
        }
    }
}

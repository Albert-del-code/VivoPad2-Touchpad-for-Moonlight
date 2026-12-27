from pathlib import Path
import sys
root=Path(sys.argv[1])
game=root/'smali/com/limelight/Game.smali'
cap=root/'smali/com/limelight/binding/input/capture/AndroidNativePointerCaptureProvider.smali'
g=game.read_text()
def once(s,a,b):
 if s.count(a)!=1:raise RuntimeError(f'expected one match: {a[:100]!r}, got {s.count(a)}')
 return s.replace(a,b,1)
def editmethod(s,signature,fn):
 a=s.index('.method '+signature);b=s.index('.end method',a)+len('.end method')
 return s[:a]+fn(s[a:b])+s[b:]
cls='Lcom/limelight/binding/input/vivopad/VivoPadInput;'
g=once(g,'.field private conn:Lcom/limelight/nvstream/NvConnection;',f'.field private conn:Lcom/limelight/nvstream/NvConnection;\n\n.field private vivoPad:{cls}')
methods=f'''
.method private resetVivoPad()V
    .locals 1
    iget-object v0, p0, Lcom/limelight/Game;->vivoPad:{cls}
    if-eqz v0, :vivo_reset_done
    invoke-virtual {{v0}}, {cls}->reset()V
    :vivo_reset_done
    return-void
.end method

.method private handleVivoPad(Landroid/view/View;Landroid/view/MotionEvent;)Z
    .locals 4
    invoke-static {{p2}}, {cls}->isPadMotion(Landroid/view/MotionEvent;)Z
    move-result v0
    if-eqz v0, :vivo_not_pad
    iget-object v1, p0, Lcom/limelight/Game;->conn:Lcom/limelight/nvstream/NvConnection;
    if-eqz v1, :vivo_not_pad
    iget-object v0, p0, Lcom/limelight/Game;->vivoPad:{cls}
    if-nez v0, :vivo_pad_ready
    new-instance v0, {cls}
    invoke-direct {{v0, v1}}, {cls}-><init>(Lcom/limelight/nvstream/NvConnection;)V
    iput-object v0, p0, Lcom/limelight/Game;->vivoPad:{cls}
    :vivo_pad_ready
    iget-object v1, p0, Lcom/limelight/Game;->prefConfig:Lcom/limelight/preferences/PreferenceConfiguration;
    iget v1, v1, Lcom/limelight/preferences/PreferenceConfiguration;->touchpadMouseSpeed:I
    iget-object v2, p0, Lcom/limelight/Game;->streamView:Lcom/limelight/ui/StreamView;
    invoke-virtual {{v0, p1, p2, v2, v1}}, {cls}->handle(Landroid/view/View;Landroid/view/MotionEvent;Landroid/view/View;I)Z
    move-result v0
    return v0
    :vivo_not_pad
    const/4 v0, 0x0
    return v0
.end method

'''
g=once(g,'.method private handleMotionEvent(Landroid/view/View;Landroid/view/MotionEvent;)Z',methods+'.method private handleMotionEvent(Landroid/view/View;Landroid/view/MotionEvent;)Z')
def motion(s):
 return once(s,'    :cond_0\n    invoke-virtual/range {p2 .. p2}, Landroid/view/MotionEvent;->getSource()I','''    :cond_0
    invoke-direct {v0, v1, v2}, Lcom/limelight/Game;->handleVivoPad(Landroid/view/View;Landroid/view/MotionEvent;)Z
    move-result v5
    if-eqz v5, :vivo_continue
    return v5
    :vivo_continue
    invoke-virtual/range {p2 .. p2}, Landroid/view/MotionEvent;->getSource()I''')
g=editmethod(g,'private handleMotionEvent(Landroid/view/View;Landroid/view/MotionEvent;)Z',motion)
g=editmethod(g,'private setInputGrabState(Z)V',lambda s:once(s,'    :cond_0\n    invoke-virtual {v0}', '''    :cond_0
    invoke-direct {p0}, Lcom/limelight/Game;->resetVivoPad()V
    invoke-virtual {v0}'''))
g=editmethod(g,'public onWindowFocusChanged(Z)V',lambda s:once(s,'    .locals 1\n','''    .locals 1
    if-nez p1, :vivo_focused
    invoke-direct {p0}, Lcom/limelight/Game;->resetVivoPad()V
    :vivo_focused
'''))
for method in ['protected onPause()V','protected onDestroy()V']:
 g=editmethod(g,method,lambda s: s[:s.index('\n',s.index('    .locals '))+1]+'\n    invoke-direct/range {p0 .. p0}, Lcom/limelight/Game;->resetVivoPad()V\n'+s[s.index('\n',s.index('    .locals '))+1:])
game.write_text(g)
c=cap.read_text()
c=editmethod(c,'private hasCaptureCompatibleInputDevice()Z',lambda s:once(s,'    :cond_0\n    const/16 v5, 0x1002',f'''    :cond_0
    invoke-static {{v4}}, {cls}->captureCandidate(Landroid/view/InputDevice;)Z
    move-result v5
    if-eqz v5, :vivo_default
    const/4 v0, 0x1
    return v0
    :vivo_default
    const/16 v5, 0x1002'''))
cap.write_text(c)
print('Patched Game motion dispatch, scoped capture, reset on lifecycle')

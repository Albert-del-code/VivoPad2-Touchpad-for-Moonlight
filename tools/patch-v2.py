from pathlib import Path
import sys
root=Path(sys.argv[1])
p=root/'smali/com/limelight/Game.smali'
g=p.read_text()
typ='Lcom/limelight/binding/input/vivopad/VivoPadInput;'
game='Lcom/limelight/Game;'
def once(s,a,b):
 assert s.count(a)==1,(a,s.count(a))
 return s.replace(a,b,1)
def method(s,signature,fn):
 a=s.index('.method '+signature);b=s.index('.end method',a)+len('.end method')
 return s[:a]+fn(s[a:b])+s[b:]
g=once(g,'.method private resetVivoPad()V',f''' .method private startVivoPad()V
    .locals 4
    iget-boolean v0,p0,{game}->connected:Z
    if-eqz v0,:raw_done
    iget-boolean v0,p0,{game}->grabbedInput:Z
    if-eqz v0,:raw_done
    invoke-virtual {{p0}}, Landroid/app/Activity;->hasWindowFocus()Z
    move-result v0
    if-eqz v0,:raw_done
    iget-object v1,p0,{game}->conn:Lcom/limelight/nvstream/NvConnection;
    if-eqz v1,:raw_done
    iget-object v2,p0,{game}->streamView:Lcom/limelight/ui/StreamView;
    if-eqz v2,:raw_done
    iget-object v3,p0,{game}->prefConfig:Lcom/limelight/preferences/PreferenceConfiguration;
    if-eqz v3,:raw_done
    iget v3,v3,Lcom/limelight/preferences/PreferenceConfiguration;->touchpadMouseSpeed:I
    iget-object v0,p0,{game}->vivoPad:{typ}
    if-nez v0,:raw_ready
    new-instance v0,{typ}
    invoke-direct {{v0,v1}}, {typ}-><init>(Lcom/limelight/nvstream/NvConnection;)V
    iput-object v0,p0,{game}->vivoPad:{typ}
    :raw_ready
    invoke-virtual {{v0,p0,v2,v3}}, {typ}->startRaw(Landroid/content/Context;Landroid/view/View;I)V
    :raw_done
    return-void
.end method

.method private resetVivoPad()V'''.lstrip())
g=method(g,'private setInputGrabState(Z)V',lambda s:once(s,'    iput-boolean p1, p0, Lcom/limelight/Game;->grabbedInput:Z\n','    iput-boolean p1, p0, Lcom/limelight/Game;->grabbedInput:Z\n\n    invoke-direct {p0}, Lcom/limelight/Game;->startVivoPad()V\n'))
g=method(g,'public onWindowFocusChanged(Z)V',lambda s:once(s,'    return-void','    if-eqz p1, :raw_focus_done\n    invoke-direct {p0}, Lcom/limelight/Game;->startVivoPad()V\n    :raw_focus_done\n    return-void'))
g=method(g,"private stopConnection()V",lambda s:s[:s.index("\n",s.index("    .locals "))+1]+"\n    invoke-direct/range {p0 .. p0}, Lcom/limelight/Game;->resetVivoPad()V\n"+s[s.index("\n",s.index("    .locals "))+1:])
p.write_text(g)
p=root/'smali/com/limelight/PcView.smali'
s=p.read_text()
s=method(s,'protected onCreate(Landroid/os/Bundle;)V',lambda s:once(s,'    invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V','    invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V\n    invoke-static {p0}, Lcom/limelight/binding/input/vivopad/RawPadBridge;->prepare(Landroid/content/Context;)V'))
p.write_text(s)

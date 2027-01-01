"""The spear, with long flowing arcs: a low stance with the point down, two sweeps that run into each other, a deep lunge, and a whole turn for the heavy hit. Run from the repo: python3 build-setup/fight_moves/spear.py"""
import json,numpy as np
import moves as S
from math import *
X=[1,.05,0]; UP=[.12,1,0]
G=dict(hip=[0,9.5,-.4],yaw=-52,chest=[4,-50,0],grip=[-6.6,17.2,-3],blade=[.22,-.24,.945],plane=X,left=-8.5,footL=[3,0,6.4],footR=[-4,0,-6.2])
GF=dict(grip=[-10,17.2,8],blade=[.24,-.05,.97],plane=X,left=-9,look=[0,0,0])
g=lambda n:G[n]; gf=lambda n:GF[n]
def end(e,o,f):
    for n in('hip','yaw','chest','grip','blade','plane','left'): o[n].append([e if n!='hip' else e-.06,G[n]])
    for n in('grip','blade','plane','left','look'): f[n].append([e,GF[n]])
    o['fp']=f; return o
w,h,f,e=.3,.44,.68,1.34
cut1=end(e,dict(wind=w,hit=h,follow=f,end=e,step=[[0,0],[.08,0],[w,4],[h,11.5,'in'],[f,13,'out'],[e,13]],
 hip=[[0,g('hip')],[w-.03,[-1,10,-2]],[h-.02,[0,9,.8],'in'],[f-.02,[.9,8.3,1.6],'out'],[f+.16,[.8,8.5,1.4]]],
 yaw=[[0,-52],[w-.05,-78],[h-.03,-8,'in'],[f-.04,40,'out'],[f+.16,42]],
 chest=[[0,g('chest')],[w-.02,[-7,-88,-8]],[h-.01,[9,-8,5],'in'],[f,[16,54,11],'out'],[f+.16,[15,55,10]]],
 grip=[[0,g('grip')],[w*.5,[-9,17.5,-3.4]],[w,[-9.4,20.6,-3.6]],[h,[-4,17.4,8.2],'in'],[f,[4.6,13.6,8.6],'out'],[f+.16,[5.2,13.4,7.6],'soft']],
 blade=[[0,g('blade')],[w*.5,[-.62,.1,.78]],[w+.02,[-.84,.44,-.32]],[h,[-.1,.03,1],'in'],[f+.03,[.9,-.36,.24],'out'],[f+.2,[.84,-.44,-.06],'soft']],
 plane=[[0,X],[w*.5,UP],[f+.2,UP]],left=[[0,-8.5],[w,-3.5],[h,-6.5],[f,-6.5],[f+.16,-5.5]],
 footL=[[0,g('footL')],[.1,g('footL')],[.2,[3,1,9]],[w,[3,0,10]],[f+.3,[3,0,10]],[f+.44,[3,1.1,15]],[e-.06,[3,0,19.4]]],
 footR=[[0,g('footR')],[w-.08,g('footR')],[w+.04,[-3.6,1.8,7]],[h,[-3,0,19]],[f+.24,[-3,0,19]],[f+.38,[-3.6,1,13]],[e-.12,[-4,0,6.8]]]),
 dict(grip=[[0,gf('grip')],[w,[-13,19,8]],[h,[-5.5,17,16],'in'],[f,[7.5,13.2,15],'out'],[f+.16,[8,13,13.5],'soft']],
  blade=[[0,gf('blade')],[w*.5,[-.4,.3,.86]],[w+.02,[-.84,.46,.28]],[h,[.06,.16,.98],'in'],[f+.03,[.93,-.14,.33],'out'],[f+.2,[.95,-.24,.1],'soft']],
  plane=[[0,X],[w*.5,UP],[f+.2,UP]],left=[[0,-9],[w,-5],[h,-7.5],[f,-7]],look=[[0,[0,0,0]],[w,[-1.4,-2.6,1.6]],[h,[.8,.5,-1.6],'in'],[f,[1.8,2.8,-2.2],'out']]))
w,h,f,e=.3,.44,.68,1.34
cut2=end(e,dict(wind=w,hit=h,follow=f,end=e,step=[[0,0],[.06,0],[w,4],[h,11.5,'in'],[f,13,'out'],[e,13]],
 hip=[[0,[.8,8.5,1.4]],[w-.03,[1.2,8.1,-.8]],[h-.02,[0,9,.8],'in'],[f-.02,[-.9,10.4,1],'out'],[f+.16,[-.8,10.2,.8]]],
 yaw=[[0,42],[w-.05,58],[h-.03,4,'in'],[f-.04,-46,'out'],[f+.16,-50]],
 chest=[[0,[15,55,10]],[w-.02,[17,80,10]],[h-.01,[8,8,-4],'in'],[f,[-7,-64,-10],'out'],[f+.16,[-7,-66,-9]]],
 grip=[[0,[5.2,13.4,7.6]],[w,[6.4,11.4,1.6]],[h,[-1.2,15.6,9.4],'in'],[f,[-9.6,20.4,3.6],'out'],[f+.16,[-9.8,20.8,2],'soft']],
 blade=[[0,[.86,-.42,0]],[w+.02,[.66,-.5,-.56]],[w+.08,[.96,-.26,.06],'in'],[h,[.06,-.03,1],'lin'],[f+.03,[-.84,.46,.3],'out'],[f+.2,[-.72,.68,-.06],'soft']],
 plane=[[0,UP],[f+.2,UP]],left=[[0,-5.5],[w,-4.5],[h,-6.5],[f,-3],[f+.16,-3]],
 footL=[[0,[3,0,-3]],[w-.08,[3,0,-3]],[w+.04,[3.4,1.8,8]],[h,[3,0,19]],[e,[3,0,19.4]]],
 footR=[[0,[-3,0,6]],[f+.2,[-3.2,0,6]],[f+.34,[-3.7,.9,6.6]],[e-.12,[-4,0,6.8]]]),
 dict(grip=[[0,[8,13,13.5]],[w,[12,12,8]],[h,[2,16.2,16.5],'in'],[f,[-12.6,18,13],'out'],[f+.16,[-13,18.4,11.5],'soft']],
  blade=[[0,[.95,-.24,.1]],[w+.02,[.95,-.2,.24]],[h,[.02,.12,.99],'in'],[f+.03,[-.82,.42,.4],'out'],[f+.2,[-.78,.56,.26],'soft']],
  plane=[[0,UP],[f+.2,UP]],left=[[0,-7],[w,-5.5],[h,-7.5],[f,-4.5]],look=[[0,[1,2,-1.6]],[w,[.8,3,-2]],[h,[.2,-.4,1.4],'in'],[f,[-1.6,-2.8,2.2],'out']]))
# far back, low, and straight out
def lunge(w,h,f,e,start):
    a=(lambda n,b:g(n)) if start else (lambda n,b:b)
    b=(lambda n,c:gf(n)) if start else (lambda n,c:c)
    fl=[3,0,6.4]; fr=[-4,0,-6.2]
    return end(e,dict(wind=w,hit=h,follow=f,end=e,tilt=1,step=[[0,0],[.1,0],[w,3],[h,13,'in'],[f,14.5,'out'],[e,14.5]],
     hip=[[0,a('hip',[-.8,10.2,.8])],[w-.03,[-1,8.6,-4.2]],[h-.02,[0,7.6,3.4],'in'],[f,[0,7.3,4],'out'],[f+.16,[0,7.9,3]]],
     yaw=[[0,-52],[w-.04,-76],[h-.03,-18,'in'],[f,-12,'out']],
     chest=[[0,a('chest',[-7,-66,-9])],[w-.02,[-6,-84,-4]],[h-.01,[20,-20,3],'in'],[f,[24,-12,3],'out'],[f+.16,[18,-22,2]]],
     grip=[[0,a('grip',[-9.8,20.8,2])],[w,[-8.4,17.4,-9]],[h,[-3.6,17.2,14],'in'],[f,[-3.3,16.9,15],'out'],[f+.18,[-5,16.4,7],'io']],
     blade=[[0,a('blade',[-.72,.68,-.06])],[w*.55,[-.1,.34,.93]] if not start else [w*.55,[.18,-.14,.97]],[w,[.16,-.04,.985]],[h,[.07,0,1],'in'],[f+.06,[.07,0,1]]],
     plane=[[0,a('plane',UP)],[w*.8,X],[f,X]],left=[[0,a('left',-3)],[w,-10.5],[h,-1,'in'],[f,-.6],[f+.18,-5]],
     footL=[[0,fl],[w-.1,fl],[w,[3,1.6,12]],[h-.01,[3,0,26.5]],[f+.2,[3,0,26.5]],[f+.34,[3,1,23]],[e-.06,[3,0,20.9]]],
     footR=[[0,fr],[h,[-4.2,0,-4]],[f,[-4,0,-2]],[f+.14,[-4,0,0]],[f+.34,[-4,1.2,5]],[e-.1,[-4,0,8.3]]]),
     dict(grip=[[0,b('grip',[-13,18.4,11.5])],[w,[-11.4,16.6,.5]],[h,[-5.6,17.6,21],'in'],[f,[-5.4,17.5,22.5],'out'],[f+.18,[-8,16.6,13]]],
      blade=[[0,b('blade',[-.78,.56,.26])],[w*.55,[-.1,.3,.95]] if not start else [w*.55,[.23,0,.97]],[w,[.22,.05,.97]],[h,[.11,.055,.99],'in'],[f+.06,[.11,.055,.99]]],
      plane=[[0,b('plane',UP)],[w*.8,X],[f,X]],left=[[0,b('left',-4.5)],[w,-11],[h,-1.5,'in'],[f,-1.2]],look=[[0,[0,0,0]],[w,[-1,-1.6,1]],[h,[1.4,.4,-.5],'in'],[f,[2,.5,-.6],'out']]))
cut3=lunge(.34,.48,.7,1.4,False); stab=lunge(.27,.4,.6,1.25,True)
# a whole turn with the spear at arm's length: once over the head, and then around
def heavy():
    w,h,f,e=.66,.84,1.1,1.9
    T=[(.3,-84,-122,16),(.42,-20,-50,34),(.52,60,40,42),(.62,142,130,34),(.72,226,222,18),(.78,280,296,8),(h,338,360,0),(.94,372,418,-10),(f,402,446,-17),(f+.18,404,452,-18)]
    o=dict(wind=w,hit=h,follow=f,end=e,step=[[0,0],[.3,0],[w,7],[h,13,'lin'],[f,15,'out'],[e,15]],hip=[[0,g('hip')],[.3,[-.8,8.4,-1.6]],[.52,[0,11.2,0]],[.72,[0,10.2,0]],[h,[0,8.6,.6]],[f,[.6,7.7,1.2],'out'],[f+.18,[.6,7.8,1.1]]],
     yaw=[[0,-52]],chest=[[0,g('chest')]],grip=[[0,g('grip')]],blade=[[0,g('blade')]],plane=[[0,X],[.2,UP],[f+.18,UP]],left=[[0,-8.5],[.3,-4],[.52,-6],[h,-6.5],[f,-6.5]],footL=[[0,g('footL')]],footR=[[0,g('footR')]])
    for i,(t,c,b,up) in enumerate(T):
        last=t>h; k='lin' if .3<t<=h else 'out'
        o['yaw'].append([t,c-6 if t<h else c-14,k]); o['chest'].append([t,[0 if t<.7 else 9 if t<=h else 17,c,-8 if t<.5 else 4 if t<=h else 10],k])
        a=radians(c); r=8.6 if t>.3 else 3; off=radians(-22); y={.3:17,.42:21.5,.52:23.5,.62:21.5,.72:18.4,.78:17.4}.get(t,17 if t==h else 14.2 if t<f else 13.2)
        o['grip'].append([t,[sin(a+off)*r if t>.3 else -9.2,y,cos(a+off)*r if t>.3 else -4],k])
        th,u=radians(b),radians(up); o['blade'].append([t,[sin(th)*cos(u),sin(u),cos(th)*cos(u)],k])
    o['yaw'][-1][0]=f+.18
    for n in('yaw','chest'): pass
    for n,s in(('footL',1),('footR',-1)):
        for t,yw,l,z in((.28,-62,0,0),(.44,0,1.3 if s>0 else 0,2.5),(.54,80,0,4),(.64,150,0 if s>0 else 1.5,6.5),(.74,250,0,9.5),(h,335,0,12.5),(f+.2,385,0,15)):
            a=radians(yw); o[n].append([t,[round(s*3.4*cos(a)+sin(a)*(1.5*s),2),l,round(-s*3.4*sin(a)*-1*-1+cos(a)*1.5*s+z+ (0 if abs(t-h)>.01 else 1.5),2)]])
        o[n].append([e-.06,[3,0,21.4] if s>0 else [-4,0,8.8]])
    fp=dict(grip=[[0,gf('grip')],[.3,[-14,17,6]],[.44,[-5,24.5,12]],[.54,[8,22,9]],[.63,[12,14,0]],[.72,[-6,11,-4],'lin'],[.78,[-14,15,7],'lin'],[h,[-5,16.6,17],'lin'],[f,[8,12.8,15],'out'],[f+.18,[8.4,12.6,13.6]]],
     blade=[[0,gf('blade')],[.3,[-.84,.4,.1]],[.44,[-.35,.66,.66]],[.54,[.75,.5,.42],'lin'],[.63,[.75,.15,-.6],'lin'],[.72,[-.62,.05,-.78],'lin'],[.78,[-.98,.08,.16],'lin'],[h,[0,.1,1],'lin'],[f,[.94,-.16,.3],'out'],[f+.18,[.95,-.22,.12]]],
     plane=[[0,X],[.2,UP],[f+.18,UP]],left=[[0,-9],[.3,-6],[h,-7.5],[f,-7]],look=[[0,[0,0,0]],[.3,[-1,-3,2]],[.54,[-2.5,2.5,-2.5]],[.74,[0,-3,2.5]],[h,[1.6,.6,-2]],[f,[3,3.2,-2.8],'out']])
    o['chest'].append([e,[4,310,0]]); o['yaw'].append([e,308])
    for n in('hip','grip','blade','plane','left'): o[n].append([e if n!='hip' else e-.06,G[n]])
    for n in fp: fp[n].append([e,GF[n]])
    o['fp']=fp; return o
def still(t,end=None,**k):
    o={}
    for n in('hip','yaw','chest','grip','blade','plane','left','footL','footR'): o[n]=[[0,G[n]],[t,k.get(n,G[n]),'out']]+([[end*.55,k.get(n,G[n])],[end,G[n]]] if end else [])
    o['fp']={n:[[0,GF[n]],[t,k.get('f'+n,GF[n]),'out']]+([[end*.55,k.get('f'+n,GF[n])],[end,GF[n]]] if end else []) for n in('grip','blade','plane','left','look')}
    return dict(wind=t,hit=t,follow=t,end=end or t,step=[[0,0]],**o)
Z=[0,0,1]
S.M=dict(guard=still(.1),cut1=cut1,cut2=cut2,cut3=cut3,heavy=heavy(),stab=stab,
 block=still(.13,hip=[-.4,9.3,-1],yaw=-40,chest=[-3,-34,-3],grip=[-3.4,9.6,8.2],blade=[.3,.95,.06],plane=Z,left=-9.5,fgrip=[-7.5,9.5,18],fblade=[.36,.93,.06],fplane=Z,fleft=-9.5),
 parry=still(.07,.5,hip=[.3,9.6,1],yaw=-14,chest=[5,-4,6],grip=[1,10.4,11],blade=[-.42,.9,.12],plane=Z,left=-9,fgrip=[-1,10.5,19.5],fblade=[-.3,.94,.12],fplane=Z,fleft=-9.5,flook=[-1.2,1.6,-2]),
 dodge=still(.11,.56,hip=[-.6,7.6,-3.4],yaw=-72,chest=[-20,-82,-10],grip=[-8.4,12.6,-4.6],blade=[-.34,-.12,-.93],plane=UP,left=-2.5,footL=[3.2,0,8.4],footR=[-4.4,0,-8],fgrip=[-14,13,6],fblade=[-.8,-.1,.58],fplane=UP,fleft=-5,flook=[-2.4,-1.6,2.4]),
 stagger=still(.12,1.5,hip=[.6,9.2,-3.6],yaw=-62,chest=[-17,-60,-12],grip=[-9.6,13,-3],blade=[-.1,.62,.78],left=-6,footL=[3.4,0,3.6],footR=[-4.4,0,-8.8],fgrip=[-13,11.5,12],fblade=[.1,.5,.86],flook=[-4,-3,3]))
# past the ear, and away
w,h,f,e=.42,.54,.72,1.1
S.M['throw']=dict(wind=w,hit=h,follow=f,end=e,tilt=1,step=[[0,0],[.14,0],[w,4],[h,12,'in'],[f,13,'out'],[e,13]],
 hip=[[0,G['hip']],[w-.03,[-1,10.4,-4]],[h-.02,[0,9.4,2],'in'],[f,[.6,8.8,3],'out'],[e-.06,G['hip']]],yaw=[[0,-52],[w-.05,-80],[h-.03,-10,'in'],[f,24,'out'],[e-.1,-52]],
 chest=[[0,G['chest']],[w-.02,[-16,-86,-8]],[h-.01,[14,-6,4],'in'],[f,[32,40,8],'out'],[e-.04,G['chest']]],
 grip=[[0,G['grip']],[w,[-8.6,24.6,-6.5]],[h,[-3.4,22.6,11],'in'],[f,[3.6,11.4,12],'out'],[e,G['grip']]],blade=[[0,G['blade']],[w,[.1,.12,.98]],[h,[.03,.05,1]],[f,[.03,-.1,1]],[e,G['blade']]],plane=[[0,X]],left=[[0,-8.5]],
 handL=[[0,[-4.7,15,5]],[w,[4,19,11]],[h,[8.5,15,3]],[f,[9,12.5,-3]],[e,[-4.7,15,5]]],
 footL=[[0,G['footL']],[.16,G['footL']],[w-.1,[3,2,13]],[w+.02,[3,0,19]],[e,[3,0,19.4]]],footR=[[0,G['footR']],[h,[-4,0,-3]],[f,[-4,0,0]],[f+.18,[-4,1.4,4]],[e-.06,[-4,0,6.8]]],
 fp=dict(grip=[[0,GF['grip']],[w,[-10.5,24.5,6]],[h,[-5,23,19],'in'],[f,[4,12,18],'out'],[e,GF['grip']]],blade=[[0,GF['blade']],[w,[.16,-.02,.99]],[h,[.06,-.02,1]],[f,[.06,-.1,1]],[e,GF['blade']]],plane=[[0,X]],left=[[0,-9]],handL=[[0,[-7.8,16.7,16.7]],[w,[8,17,20]],[h,[13,10,12]],[e,[-7.8,16.7,16.7]]],look=[[0,[0,0,0]],[w,[-2,-2,1.6]],[h,[1,.6,-1.4],'in'],[f,[2.4,2,-2],'out'],[e,[0,0,0]]]))
if __name__=='__main__':
    for n,m in S.M.items():
        for c in [*m.items(),*m['fp'].items()]:
            if isinstance(c[1],list): ts=[k[0] for k in c[1]]; assert ts==sorted(ts),(n,c[0],ts)
    open('rhys-combat-mod/src/main/resources/assets/rhys_combat/fight/spear.json','w').write(S.dump())

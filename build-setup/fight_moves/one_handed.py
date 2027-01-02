"""The normal sword, with a shield and alone. The left hand has its own place ('handL'), and 'face' is where the shield points. Run from the repo: python3 build-setup/fight_moves/one_handed.py"""
import copy
import moves as S
def warp(m,new):
    import numpy as np
    old=[0,m['wind'],m['hit'],m['follow'],m['end']]; new=[0]+new
    w=lambda ks:[[float(np.interp(k[0],old,new)) if k[0]<=old[-1] else new[-1],*k[1:]] for k in ks]
    o={k:w(v) if isinstance(v,list) else v for k,v in m.items()}; o['fp']={k:w(v) for k,v in m['fp'].items()}; o.update(wind=new[1],hit=new[2],follow=new[3],end=new[4]); return o
B=copy.deepcopy(S.M); PL=[.8,.55,-.25]; UP=[-.3,.95,0]; X=[1,.1,0]; Z=[0,0,1]
def make(shield):
    L=[5,14.6,8] if shield else [6.6,12.4,3]; FL=[12.5,9.5,15] if shield else [14,2,6]; FACE=[.3,0,1]
    G=dict(grip=[-7.8,15.2,2],blade=[-.22,.92,.32],plane=PL,handL=L,face=FACE); GF=dict(grip=[-9,13.8,15.5],blade=[.1,.92,.37],plane=PL,handL=FL,face=[.12,0,1])
    out={}
    def swing(name,src,T,ch,fp,tilt=0):
        m=warp(B[src],T); m.pop('tilt',0)
        if tilt: m['tilt']=1
        e=T[3]
        for o,c,g in((m,ch,G),(m['fp'],fp,GF)):
            for n in('grip','blade','plane','handL','face'): o[n]=[[0,c.get('from',{}).get(n,g[n])]]+c.get(n,[])+[[e,g[n]]]
            o.pop('from',0)
        if 'go' in m:   # the big sword's first cut has its own way of moving forward, so that goes into the hips here
            go=m.pop('go'); import numpy as np
            f=lambda ks,t:float(np.interp(t,[k[0] for k in ks],[k[1] for k in ks]))
            m['hip']=[[k[0],[k[1][0],k[1][1],round(k[1][2]+f(go,k[0])-f(m['step'],k[0]),3)],*k[2:]] for k in m['hip']]
        out[name]=m
    back=lambda t,a,b:[[t[0],[5.5,15.5,7] if shield else [7,14,4]],[t[1],a],[t[2],b]]
    w,h,f,e=T=[.23,.34,.52,1.0]
    lo=[8.4,13,1.5] if shield else [8.6,12,-2.5]
    swing('cut1','cut1',T,dict(grip=[[w,[-9.4,20.4,-2]],[h,[-2.6,17.2,13.4],'in'],[f,[4.6,12.4,11],'out'],[f+.12,[4.8,12.6,10],'soft']],blade=[[w+.02,[-.5,.5,-.7]],[h,[.02,.16,1],'in'],[f+.02,[.84,-.42,.34],'out'],[f+.14,[.8,-.36,.44],'soft']],handL=back((w,h,f),[7.6,14,3.5],lo),face=[[h,[.75,0,.65]],[f+.1,[.9,0,.45]]]),
     dict(grip=[[w,[-12.5,19.6,13]],[h,[-3.4,17,19],'in'],[f,[8,12.6,17],'out'],[f+.12,[7.8,12.8,16.4],'soft']],blade=[[w+.02,[-.5,.8,-.1]],[h,[.25,.45,.85],'in'],[f+.02,[.93,-.1,.35],'out'],[f+.14,[.9,0,.42],'soft']],handL=[[h,[15,8,12]]],face=[]))
    w,h,f,e=T=[.23,.34,.52,1.0]; A=dict(grip=[4.8,12.6,10],blade=[.8,-.36,.44],handL=lo,face=[.9,0,.45]); AF=dict(grip=[7.8,12.8,16.4],blade=[.9,0,.42],handL=[15,8,12])
    swing('cut2','cut2',T,dict({'from':A},grip=[[w,[6.6,16.4,4.6]],[h,[-1.6,17,13.4],'in'],[f,[-9.8,15.6,8],'out'],[f+.12,[-9.6,15.6,7.4],'soft']],blade=[[w*.6,[.97,.05,0]],[w+.02,[.72,.36,-.6]],[h,[0,.12,1],'in'],[f+.02,[-.9,-.08,.42],'out'],[f+.14,[-.86,.02,.5],'soft']],plane=[[0.01,PL],[w*.6,UP],[f+.14,UP]],handL=[[h,[7.6,13.6,5]]],face=[[h,[.6,0,.8]]]),
     dict({'from':AF},grip=[[w,[10.5,16,14.5]],[h,[1,17,19],'in'],[f,[-12,14.4,17],'out'],[f+.12,[-11.8,14.4,16.6],'soft']],blade=[[w+.02,[.82,.5,-.1]],[h,[.05,.36,.93],'in'],[f+.02,[-.86,.16,.48],'out'],[f+.14,[-.82,.24,.52],'soft']],plane=[[w*.6,UP],[f+.14,UP]]))
    w,h,f,e=T=[.3,.42,.6,1.15]; A=dict(grip=[-9.6,15.6,7.4],blade=[-.86,.02,.5]); AF=dict(grip=[-11.8,14.4,16.6],blade=[-.82,.24,.52])
    swing('cut3','cut3',T,dict({'from':A},grip=[[w*.6,[-7.4,23,4]],[w,[-6,25.4,.4]],[h,[-3.4,18,14.2],'in'],[f,[-2,9.4,11.4],'out'],[f+.14,[-2.2,10.2,11],'soft']],blade=[[w*.55,[-.34,.92,.1]],[w+.02,[-.14,.42,-.9]],[h-.04,[-.05,.95,.3],'in'],[h,[0,.1,1],'lin'],[f,[.06,-.58,.8],'out'],[f+.15,[.06,-.44,.86],'soft']],plane=[[w*.55,X],[f+.15,X]],handL=[[w,[4,16.6,9]],[h,[7.6,13.4,4]],[f,[8,12,2]]],face=[[h,[.7,0,.7]]]),
     dict({'from':AF},grip=[[w,[-8,25.5,13.5]],[h,[-3,18.2,19.5],'in'],[f,[-2,10,18.5],'out'],[f+.14,[-2,10.8,18],'soft']],blade=[[w+.02,[.04,.85,-.5]],[h-.04,[.03,.96,.34],'in'],[h,[.05,.35,.94],'lin'],[f,[.05,-.3,.95],'out'],[f+.15,[.05,-.2,.97],'soft']],plane=[[w*.55,X],[f+.15,X]],handL=[[h,[15,8,12]]]))
    if 1:   # the third one is a punch with the shield or the bare fist, with the whole left side behind it
        w,h,f,e=T=[.24,.35,.54,1.05]; m=warp(B['stab'],T); m.pop('tilt',0)
        m['hip']=[[0,[-.6,9.4,.8]],[w-.03,[-.4,9.6,-2.4]],[h-.02,[.2,9.2,2.6],'in'],[f,[.2,9,3.2],'out'],[e-.06,[0,10.6,0]]]
        m['yaw']=[[0,-30],[w-.04,8],[h-.03,-46,'in'],[f,-54,'out'],[e-.1,-30]]
        m['chest']=[[0,[12,-40,-7]],[w-.02,[2,26,6]],[h-.01,[13,-62,-4],'in'],[f,[17,-72,-5],'out'],[e-.04,[3,-22,0]]]
        m.update(grip=[[0,[-9.6,15.6,7.4]],[w,[-7.4,16,5]],[h,[-8.6,14,-3.4]],[f,[-8.4,13.6,-4.4],'out'],[e,G['grip']]],blade=[[0,[-.86,.02,.5]],[w,[-.6,.6,.5]],[h,[-.5,.84,-.2]],[f,[-.5,.82,-.28]],[e,G['blade']]],plane=[[0,UP],[w,PL]],
         handL=[[0,L],[w,[9.4,17,-.8]],*([[h,[2.2,18.6,15.6],'in'],[f,[-.6,18.2,16.4],'out']] if shield else [[h,[1.2,20.4,18],'in'],[f,[-.4,20.2,18.8],'out']]),[f+.14,[1.6,16.6,11.6]],[e,L]],face=[[0,FACE],[w*.8,[.97,.06,.2]],[w,[1,.1,.02]],[h,[1,.16,.06],'in'],[f,[.97,.16,-.16],'out'],[f+.14,[.9,.1,.4]],[e,FACE]])
        m['fp'].update(grip=[[0,[-11.8,14.4,16.6]],[w,[-12,13,15]],[h,[-14,9,11]],[f,[-14,9,11]],[e,GF['grip']]],blade=[[0,[-.82,.24,.52]],[w,[-.3,.8,.5]],[h,[-.3,.92,.1]],[e,GF['blade']]],plane=[[0,UP],[w,PL]],
         handL=[[0,FL],[w,[17,13,9]],*([[h,[5.4,15.6,21.5],'in'],[f,[1.6,15,22.5],'out']] if shield else [[h,[4,19.4,24],'in'],[f,[1.4,19,25],'out']]),[f+.14,[6,12.6,19]],[e,FL]],face=[[0,GF['face']],[w*.8,[.95,.1,.28]],[h,[.98,.2,.1],'in'],[f,[.94,.2,-.24],'out'],[f+.14,[.8,.1,.6]],[e,GF['face']]],
         look=[[0,[0,0,0]],[w,[-.8,1.8,-1.2]],[h,[1,-1,1.6],'in'],[f,[1.6,-1.4,2],'out'],[e,[0,0,0]]])
        out['cut3']=m
    w,h,f,e=T=[.62,.76,.98,1.65]
    swing('heavy','heavy',T,dict(grip=[[w*.5,[-9.6,20,-1]],[w,[-9.4,24,-5.6]],[h,[-2.2,17.6,14.4],'in'],[f,[6,8.6,9.6],'out'],[f+.15,[6,9,8.8],'soft']],blade=[[w*.5,[-.5,.72,-.48]],[w+.02,[-.42,.16,-.9]],[h,[.02,.2,1],'in'],[f+.02,[.78,-.58,.24],'out'],[f+.17,[.74,-.52,.4],'soft']],handL=[[w,[3.6,17.4,10]],[h,[8.4,14,1]],[f,[9,12.4,-2.6]]],face=[[w,[0,.1,1]],[h,[.9,0,.45]]]),
     dict(grip=[[w,[-12.5,22,11]],[h,[-3,17.4,19.5],'in'],[f,[8.6,10.6,17],'out'],[f+.15,[8.4,11,16.4],'soft']],blade=[[w+.02,[-.5,.7,-.5]],[h,[.25,.5,.83],'in'],[f+.02,[.88,-.34,.33],'out'],[f+.17,[.86,-.26,.43],'soft']],handL=[[w,[9,13,16]],[h,[15,7,12]]]))
    w,h,f,e=T=[.22,.32,.48,.95]
    swing('stab','stab',T,dict(grip=[[w,[-8.4,15,-4.4]],[h,[-3.4,18.4,16],'in'],[f,[-3.2,18.3,16.6],'out'],[f+.12,[-5,17,11]]],blade=[[w,[.14,.03,.99]],[h,[.05,.02,1]],[f+.05,[.05,.02,1]]],plane=[[w,X],[f+.1,X]],handL=[[w,[3.4,16,9.4]],[h,[8,14,2]],[f,[8.2,13.6,1]]],face=[[h,[.8,0,.6]]]),
     dict(grip=[[w,[-10,14.8,8]],[h,[-3.6,18.2,23],'in'],[f,[-3.5,18.2,23.6],'out']],blade=[[w,[.22,.2,.95]],[h,[.12,.14,.98]],[f+.05,[.12,.14,.98]]],plane=[[w,X],[f+.1,X]],handL=[[h,[15,8,12]]]),1)
    def still(name,src,**k):
        m=copy.deepcopy(B[src]); t,e=m['wind'],m['end']
        for o,p,g in((m,'',G),(m['fp'],'f',GF)):
            for n in('grip','blade','plane','handL','face'):
                v=k.get(p+n,g[n]); o[n]=[[0,g[n]],[t,v,'out']]+([[e*.55,v],[e,g[n]]] if e>t else [])
        out[name]=m
    still('guard','guard')
    if shield:
        still('block','block',grip=[-8.6,14.6,.6],blade=[-.3,.86,.42],handL=[1.6,16.4,10],face=[.05,.06,1],fgrip=[-11,11.5,14],fhandL=[5.5,13.6,17],fface=[0,.03,1])
        still('parry','parry',grip=[-8.8,16,-1],blade=[-.4,.86,0],handL=[3.6,18,12.8],face=[.55,.16,.8],fgrip=[-12,12,13],fhandL=[7.5,15.5,20],fface=[.4,.1,.9])
    else:
        still('block','block',grip=[-6.2,15.4,10.6],blade=[.82,.55,.12],plane=Z,fgrip=[-9.4,13.8,18],fblade=[.88,.46,.1],fplane=Z)
        still('parry','parry',grip=[-4.4,18,13.4],blade=[.66,.74,.14],plane=Z,fgrip=[-6,16.5,20.5],fblade=[.72,.68,.14],fplane=Z)
    still('dodge','dodge',grip=[-8.4,13,3],blade=[-.2,.6,.77],handL=[4,14,8] if shield else [7,12,1],fgrip=[-10,11.5,15],fblade=[.1,.72,.68])
    still('stagger','stagger',grip=[-11.6,14,3],blade=[-.72,.2,.66],handL=[9.5,13.5,3],face=[.9,.3,.4],fgrip=[-13.5,10,15],fblade=[-.5,.5,.7],fhandL=[16,7,11])
    out['throw']=out['cut1']
    return out
A,C=make(True),make(False)
if __name__=='__main__':
    for nm,M in(('shield',A),('sword',C)):
        for n,m in M.items():
            for c in [*m.items(),*m['fp'].items()]:
                if isinstance(c[1],list): ts=[k[0] for k in c[1]]; assert ts==sorted(ts),(nm,n,c[0],ts)
        S.M=M; open('rhys-combat-mod/src/main/resources/assets/rhys_combat/fight/'+('sword_and_shield' if nm=='shield' else 'sword')+'.json','w').write(S.dump())

"""The battle axe: the sword's swings, with more weight behind them and only one sharp side. Run from the repo: python3 build-setup/fight_moves/axe.py"""
import copy,json,numpy as np
import moves as S
def warp(m,new):
    old=[0,m['wind'],m['hit'],m['follow'],m['end']]; new=[0]+new
    f=lambda t:float(np.interp(t,old,new)) if t<=old[-1] else new[-1]
    w=lambda ks:[[f(k[0]),*k[1:]] for k in ks]
    o={k:w(v) if isinstance(v,list) else v for k,v in m.items()}; o['fp']={k:w(v) for k,v in m['fp'].items()}
    o.update(wind=new[1],hit=new[2],follow=new[3],end=new[4]); return o
N=copy.deepcopy(S.M)
A={'cut1':warp(N['cut1'],[.44,.59,.84,1.62]),'cut2':warp(N['cut2'],[.42,.57,.82,1.6]),'cut3':warp(N['cut3'],[.48,.63,.9,1.75]),'heavy':warp(N['heavy'],[.9,1.07,1.36,2.35]),'stab':warp(N['stab'],[.34,.46,.66,1.25])}
for n in('guard','block','parry','dodge','stagger'): A[n]=N[n]
def neg(v): return [-x for x in v]
def turn(body,w,f,e,planes,start):
    """Rolls the axe half a turn in the hands before the cut back, always across the shaft."""
    b=lambda t:np.array(at(body,t)); P=np.array(planes); ks=[]
    for u in np.linspace(0,1,7):
        t=w*.85*u; d=b(t)/np.linalg.norm(b(t)); a=np.array(start)-d*(np.array(start)@d); a/=np.linalg.norm(a); z=P-d*(P@d); z/=np.linalg.norm(z)
        ang=np.arctan2(np.cross(a,z)@d,a@z); q=ang*u*u*(3-2*u); v=a*np.cos(q)+np.cross(d,a)*np.sin(q); ks.append([float(t),[float(x) for x in v],'lin'])
    ks.append([f,[float(x) for x in P],'lin']); end=np.array(S.PL if start is S.PL else S.PF); r=f+.16
    for u in np.linspace(0,1,7)[1:]:
        t=r+(e-r)*u; d=b(t)/np.linalg.norm(b(t)); a=P-d*(P@d); a/=np.linalg.norm(a); z=end-d*(end@d); z/=np.linalg.norm(z); ang=np.arctan2(np.cross(a,z)@d,a@z); q=ang*u*u*(3-2*u); v=a*np.cos(q)+np.cross(d,a)*np.sin(q); ks.append([float(t),[float(x) for x in v],'lin'])
    ks.insert(8,[r,[float(x) for x in P],'lin']); return ks
def ease(n,u): return {'in':u**2.3,'out':1-(1-u)**2.4,'lin':u,'soft':1-(1-u)**3}.get(n,u*u*(3-2*u))
def at(ks,t):
    if t<=ks[0][0]: return ks[0][1]
    for a,b in zip(ks,ks[1:]):
        if t<=b[0]:
            u=ease(b[2] if len(b)>2 else 'io',(t-a[0])/(b[0]-a[0])); x,y=(np.array(v[1])/np.linalg.norm(v[1]) for v in(a,b)); w=np.arccos(np.clip(x@y,-1,1)); return x if w<1e-4 else (x*np.sin((1-u)*w)+y*np.sin(u*w))/np.sin(w)
    return ks[-1][1]
c=A['cut2']; c['plane']=turn(c['blade'],c['wind'],c['follow'],c['end'],neg(S.P2),S.PL); c['fp']['plane']=turn(c['fp']['blade'],c['wind'],c['follow'],c['end'],[.3,-.94,.34],S.PF)
for n,g,b in(('block',[-12.5,11.5,18],[.93,.36,.1]),('parry',[-9.5,14.5,20],[.8,.58,.14])):
    A[n]=copy.deepcopy(A[n])
    for k in A[n]['fp']['grip'][1:3]: k[1]=g
    for k in A[n]['fp']['blade'][1:3]: k[1]=b
A['parry']['fp']['grip'][-1][1]=S.GF['grip']; A['parry']['fp']['blade'][-1][1]=S.GF['blade']
# more of the body goes into it
for n in('cut1','cut2','cut3','heavy'):
    for k in A[n]['chest'][1:-1]: k[1]=[k[1][0]*1.12,k[1][1]*1.1,k[1][2]]
    for k in A[n]['hip'][1:-1]: k[1]=[k[1][0],k[1][1]-.35,k[1][2]]
S.M=A
if __name__=='__main__':
    for n,m in A.items():
        for c in [*m.items(),*m['fp'].items()]:
            if isinstance(c[1],list): ts=[k[0] for k in c[1]]; assert ts==sorted(ts),(n,c[0],ts)
    open('rhys-combat-mod/src/main/resources/assets/rhys_combat/fight/battle_axe.json','w').write(S.dump())

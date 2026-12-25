/* Same rules as game/Progress.kt, run over the sample observations */
const G={per:'mat',th:'light',lang:'ca',size:'pixel',gd:'s'};const L=(ca,en)=>G.lang=='ca'?ca:en;
const T=D.T,PL=D.PL,RK=['mediterranean_europe','east_africa','caribbean'],RC={mediterranean_europe:'m',east_africa:'e',caribbean:'k'};
const RN={mediterranean_europe:['Europa mediterrània','Mediterranean Europe'],east_africa:['Àfrica oriental','East Africa'],caribbean:['Carib','Caribbean'],temperate_europe:['Europa temperada','Temperate Europe']};
const rn=r=>L(...RN[r]);const rde=r=>({mediterranean_europe:'de l’Europa mediterrània',east_africa:'de l’Àfrica oriental',caribbean:'del Carib'})[r];const SR=Object.fromEntries(D.S.map(s=>[s[0],s]));const sn=k=>L(SR[k][1],SR[k][2]);
const CLS=[['birds','Ocells','Birds'],['mammals','Mamífers','Mammals'],['reptiles','Rèptils','Reptiles'],['amphibians','Amfibis','Amphibians'],['fish','Peixos','Fish']];
const cls=t=>SR[T[t][3]][3];const TODAY='2026-12-24';
const nm=t=>G.lang=='ca'&&T[t][1]||T[t][2]||T[t][0];const nmIt=t=>nm(t)==T[t][0];
const COUNTRY={mull:'GB',nai:'KE',amb:'KE',mara:'KE',ser:'TZ',ngo:'TZ',zan:'TZ',zap:'CU',vin:'CU',coco:'CU',cocor:'CU',cam:'FR'};
const AT={llob:'al delta del Llobregat',medes:'a l’Estartit',mara:'al Masai Mara',ser:'al Serengeti',ngo:'al Ngorongoro',mull:'a l’illa de Mull',cam:'a les Santes Maries de la Mar',meno:'a es Mercadal'};
const pn=p=>L(PL[p][0],PL[p][1]);const at=p=>L(AT[p]||'a '+PL[p][0],'at '+PL[p][1]);
const dt=(d,o)=>new Intl.DateTimeFormat(G.lang=='ca'?'ca':'en-GB',{timeZone:'UTC',...o}).format(new Date(d+'T12:00Z'));
const dl=d=>dt(d,{day:'numeric',month:'long',year:'numeric'}),dm=d=>dt(d,{day:'numeric',month:'short'}).replace(/^(\d+) (de |d’)/,'$1 '),my=d=>dt(d,{month:'long',year:'numeric'}),ds=d=>dt(d,{day:'numeric',month:'short',year:'numeric'}).replace(/ de(l)? | d’/g,' ').replace(/\./g,'');
const MON=()=>[...Array(12)].map((_,i)=>dt(`2026-${String(i+1).padStart(2,'0')}-10`,{month:'narrow'}).toUpperCase());
const num=n=>new Intl.NumberFormat(G.lang=='ca'?'ca':'en-GB',{useGrouping:'always'}).format(n);
const days=(a,b)=>Math.round((new Date(b)-new Date(a))/864e5);
const LV=[['Turista','Tourist',0],['Explorador/a','Explorer',500],['Naturalista','Naturalist',2500],['Rastrejador/a','Tracker',10000],['Guarda de camp','Field Ranger',30000],['Guarda major','Master Ranger',75000],['Guarda de llegenda','Legendary Ranger',200000]];
const lv=i=>L(LV[i][0],LV[i][1]);const PLATES=[1,10,25,50,100,250];const plates=n=>PLATES.filter(x=>n>=x).length;
const PLN=[['el cel','the sky'],['l’horitzó','the horizon'],['la terra i l’aigua','land and water'],['el primer pla','the foreground'],['els arbres','the trees'],['els animals','the animals']];
const DOL=+Object.keys(T).find(t=>T[t][0]=='Tursiops truncatus'),SPARSE='2026-10-31';
const M={};
function model(per){const key=per;if(M[key])return M[key];
 const src=(per[0]=='z'?[]:D.O).map((o,i)=>({i,x:o[0],day:o[1],pl:o[2],t:o[3],d:o[4],h:o[5],la:o[6],lo:o[7],ok:o[8],ph:o[9]>=0&&D.P[o[3]][o[9]]?.[0]||null,dup:o[10],reg:PL[o[2]][5]})).filter(o=>per[0]=='m'||o.d>=SPARSE);
 if(per.endsWith('+'))src.push({i:99999,x:-1,day:0,pl:'medes',t:DOL,d:TODAY,h:'10:42',la:42.05,lo:3.25,ok:0,ph:D.P[DOL]?.[0]?.[0]||null,reg:RK[0]});
 const m={obs:src,sp:new Map,reg:{},xp:0,by:{},x:new Map,pl:new Map};for(const r of RK)m.reg[r]={f:new Map};
 let ob;const add=(k,n)=>{m.xp+=n;m.by[k]=(m.by[k]||0)+n;if(n)ob.rw[k]=(ob.rw[k]||0)+n};const wk={};
 for(const o of src){ob=o;o.rw={};const w=o.t+'|'+Math.floor(days('2020-01-06',o.d)/7);wk[w]=(wk[w]||0)+1;add('obs',[10,5,5][wk[w]-1]||0);
  if(!m.sp.has(o.t)){m.sp.set(o.t,[]);o.first=1;add('new',100)}m.sp.get(o.t).push(o);o.nth=m.sp.get(o.t).length;if(o.ok)add('ok',50);
  const g=o.reg&&m.reg[o.reg];if(g&&!g.f.has(o.t)){g.f.set(o.t,o);add('reg',100);const R=D.R[o.reg];if(R.ico.includes(o.t)){add('ico',1000);if(R.ico.every(t=>g.f.has(t)))add('ico',3000)}if(R.ess.includes(o.t)&&R.ess.every(t=>g.f.has(t))){add('ess',1500);g.essDone=o.d}}
  if(o.x>=0){if(!m.x.has(o.x))m.x.set(o.x,{...D.X[o.x],i:o.x,obs:[]});m.x.get(o.x).obs.push(o)}
  if(!m.pl.has(o.pl))m.pl.set(o.pl,[]);m.pl.get(o.pl).push(o)}
 m.xs=[...m.x.values()].reverse();for(const x of m.xs){x.sp=new Set(x.obs.map(o=>o.t)).size;x.nw=x.obs.filter(o=>o.first);x.end=x.obs[x.obs.length-1].d;x.nd=new Set(x.obs.map(o=>o.d)).size;x.trip=x.pl.length>1}
 for(const r of RK){const g=m.reg[r];g.n=g.f.size;g.pl=plates(g.n);const by={};for(const t of D.R[r].t){const k=T[t][3];(by[k]??={all:[],f:0}).all.push(t);if(g.f.has(t))by[k].f++}g.ser=by}
 m.lv=LV.findLastIndex(l=>m.xp>=l[2]);const n=LV[m.lv+1];m.frac=n?(m.xp-LV[m.lv][2])/(n[2]-LV[m.lv][2]):1;m.next=n?n[2]-m.xp:0;
 return M[key]=m}
let CP=null;const cur=()=>model((CP&&CP.per||G.per)+(CP&&CP.added?'+':''));const xt=x=>x.ti?L(x.ti,x.te):pn(x.pl[0]);
const xd=x=>x.nd<2?dl(x.d):x.d.slice(0,7)==x.end.slice(0,7)?L(`${+x.d.slice(8)}–${dl(x.end)}`,`${+x.d.slice(8)}–${dl(x.end)}`):`${dt(x.d,{day:'numeric',month:'long'})} – ${dl(x.end)}`;
const score=o=>!o.ph?-9:(HERO[o.ph[0]]||0)*10+(o.first?2:0)+(o.ph[3]>1.15&&o.ph[3]<1.9?1:0)-(o.dup?6:0)+(cls(o.t)=='mammals'?1:0);
const best=(os,n=1)=>[...os].sort((a,b)=>score(b)-score(a)).slice(0,n);
/* derived awards: the first two kinds exist in the app, the rest were agreed on 25 December 2026 */
function awards(m){const a=[];for(const r of RK){const g=m.reg[r],R=D.R[r];if(!g.n&&r!=RK[0])continue;const e=R.ess.filter(t=>g.f.has(t)).length,i=R.ico.filter(t=>g.f.has(t)).length;
  a.push({k:'ess',r,g:0,n:e,of:10,ca:'Pàgina d’imprescindibles',en:'Essentials page',sub:rn(r),go:'region:'+r});a.push({k:'ico',r,g:1,n:i,of:5,ca:'Pàgina d’icones',en:'Icons page',sub:rn(r),go:'region:'+r})}
 let bs=null;for(const r of RK)for(const[k,s]of Object.entries(m.reg[r].ser))if(s.all.length>=10&&(!bs||s.f>bs.s.f))bs={r,k,s};if(bs)a.push({k:'ser',r:bs.r,n:Math.min(bs.s.f,10),of:10,ca:'Deu d’una sèrie',en:'Ten of a series',sub:sn(bs.k)});
 let bp=null;for(const[p,os]of m.pl){const q=new Set(os.map(o=>Math.floor((+o.d.slice(5,7)%12)/3))).size;if(!bp||q>bp.q)bp={p,q}}a.push({k:'sea',n:bp.q,of:4,ca:'Quatre estacions',en:'Four seasons',sub:pn(bp.p)});
 const g5=new Set([...m.sp.keys()].map(cls)).size;a.push({k:'grp',n:g5,of:5,ca:'Els cinc grups',en:'All five groups',sub:L('Ocells, mamífers, rèptils, amfibis i peixos','Birds, mammals, reptiles, amphibians and fish')});
 let by=null;for(const[t,os]of m.sp){const y=new Set(os.map(o=>o.d.slice(0,4))).size;if(!by||y>by.y)by={t,y}}a.push({k:'old',n:Math.min(by.y,3),of:3,ca:'Vells coneguts',en:'Old friends',sub:L(`${nm(by.t)}, ${by.y} ${by.y>1?'anys diferents':'any'}`,`${nm(by.t)}, ${by.y} year${by.y>1?'s':''}`)});
 return a.sort((x,y)=>(y.n>=y.of)-(x.n>=x.of)||y.n/y.of-x.n/x.of)}
const GOAL={};
/* region of the latest sighting in a guide; Essentials until complete, then the fullest series of 8 species or more */
function goal(m){const r=(m.obs.findLast(o=>m.reg[o.reg])||{}).reg||RK[0],g=m.reg[r],ess=D.R[r].ess,ef=ess.filter(t=>g.f.has(t)).length;const G1=GOAL[G.per[0]],s1=g.ser[G1];if(s1&&s1.f<s1.all.length)return{r,k:G1,all:s1.all,f:s1.f,name:sn(G1)};if(ef<ess.length)return{r,k:'ess',all:ess,f:ef,name:L('Pàgina d’imprescindibles','Essentials page')};
 const k=Object.entries(g.ser).filter(([k,s])=>s.f<s.all.length&&s.all.length>=8).sort((a,b)=>b[1].f/b[1].all.length-a[1].f/a[1].all.length)[0];return{r,k:k[0],all:k[1].all,f:k[1].f,name:sn(k[0])}}
const NOTES={'2026-01-16|Lynx pardinus':['Tres hores esperant amb fred. Va creuar el camí sense ni mirar-nos.','Three hours waiting in the cold. It crossed the track without even looking at us.'],'2024-12-24|Alcedo atthis':['Un llampec blau sobre el canal. Quan ja marxàvem, va tornar.','A blue flash over the canal. It came back just as we were leaving.'],'2026-12-19|Phoenicopterus roseus':['Se sentien abans de veure’s. N’hi havia més de dos-cents.','You could hear them before you saw them. More than two hundred.'],'2023-08-08|Panthera leo':['Dormia a deu metres del cotxe. Ningú no va dir res en mitja hora.','Asleep ten metres from the car. Nobody spoke for half an hour.'],'2023-08-06|Loxodonta africana':['Una família sencera travessant la pols, amb el Kilimanjaro al fons.','A whole family crossing the dust, with Kilimanjaro behind.'],'2025-02-08|Todus multicolor':['Més petit que el meu polze i més acolorit que tot el bosc.','Smaller than my thumb and brighter than the whole forest.'],'2024-04-12|Aquila adalberti':['La vam reconèixer per les espatlles blanques.','We knew it by its white shoulders.'],'2026-11-08|Salamandra salamandra':['Després de tres dies de pluja, al mig del camí.','After three days of rain, in the middle of the path.']};
const note=o=>{const n=NOTES[o.d+'|'+T[o.t][0]];return n?L(...n):''};

/* album number: d.json is in the agreed first order (series, order, family, scientific name). The app stores the number instead */
const NUM={};for(const r of RK){let i=0;NUM[r]={};for(const s of D.S)for(const t of D.R[r].t)if(T[t][3]==s[0])NUM[r][t]=++i}
const numOf=(t,r)=>{const q=r&&NUM[r]&&NUM[r][t]?r:RK.find(r=>NUM[r][t]);return q?NUM[q][t]:0};

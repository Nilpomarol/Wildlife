/* Flat poster artwork. Six layers per region; colours come from --k (sky) --s (sun) --a far --b middle --c front --d trees --e accent */
const f1=n=>Math.round(n*10)/10;
let UID=0;
const acacia=(x,y,s)=>`<g transform="translate(${x} ${y}) scale(${s})"><path d="M-5 0C-3-30-6-44-16-62L-11-64C-4-54-1-48 0-40 2-52 8-60 18-68L22-65C10-54 5-40 6 0Z"/><path d="M-72-66C-60-84-34-92 0-92S62-84 74-66C52-58 30-64 12-60-14-56-50-56-72-66Z"/></g>`;
const pine=(x,y,s)=>`<g transform="translate(${x} ${y}) scale(${s})"><path d="M-5 0C-3-32-4-52-10-84L-3-86C1-70 3-66 4-58 6-68 10-76 18-84L23-80C12-66 8-44 8 0Z"/><path d="M-52-80C-56-104-30-120 2-120S58-104 56-80C44-72 26-76 12-80-6-72-30-70-52-80Z"/></g>`;
const palm=(x,y,s,k=1)=>{let f='';for(const[a,l]of[[-168,62],[-140,58],[-108,46],[-68,46],[-36,60],[-8,64],[14,46],[166,44]]){const r=a*Math.PI/180,ex=Math.cos(r)*l,ey=Math.sin(r)*l*.62+l*.34,cx=Math.cos(r)*l*.55,cy=Math.sin(r)*l*.95-10;f+=`M0 0Q${f1(cx)} ${f1(cy-7)} ${f1(ex)} ${f1(ey)}Q${f1(cx)} ${f1(cy+9)} 0 5Z`}return`<g transform="translate(${x} ${y}) scale(${s*k} ${s})"><path d="M-5 0C-4-50 4-84 20-116L26-114C14-80 8-44 7 0Z"/><path transform="translate(24 -116)" d="${f}"/></g>`};
const beast=(sci,x,y,w,h,flip)=>{const t=Object.keys(D.T).find(t=>D.T[t][0]==sci),s=t&&D.T[t][5];if(!s||!s[3])return'';return`<image href="https://images.phylopic.org/images/${s[3].replace('/','/raster/')}.png" ${flip?`transform="translate(${2*x+w} 0) scale(-1 1)"`:''} x="${x}" y="${y}" width="${w}" height="${h}" preserveAspectRatio="xMidYMax meet" filter="url(#f-beast)"/>`};
const SCENE={
mediterranean_europe:{sun:[300,96,44],
 far:'<path d="M0 176L0 150 38 124 66 140 104 104 138 134 170 116 214 158 252 146 300 162 352 138 412 154V182H0Z"/>',
 mid:'<path d="M0 172C60 166 110 176 170 170S300 176 412 168V300H0Z"/>',mid2:'<path d="M0 214C70 204 130 218 210 210S340 216 412 206V218C340 228 280 220 210 222S70 218 0 226Z"/>',
 near:'<path d="M0 300V196C40 186 92 192 132 214 172 238 190 262 262 270 320 276 370 256 412 236V300Z"/>',near2:'<path d="M286 300C300 276 350 252 412 250V300Z"/>',
 tree:()=>pine(72,208,.8)+pine(150,232,.5),
 beasts:()=>beast('Capra pyrenaica',212,212,58,58)+beast('Phoenicopterus roseus',334,206,30,54)},
east_africa:{sun:[118,112,54],
 far:'<path d="M112 192L196 140C222 122 236 98 250 88L296 86C312 98 330 126 352 140L412 164V196H112Z"/>',far2:'<path d="M250 88L296 86 310 104 296 100 284 114 270 100 258 112 236 106Z"/>',
 mid:'<path d="M0 188C70 176 150 190 220 184S350 176 412 186V300H0Z"/>',mid2:'<path d="M0 222C90 206 190 226 270 214S380 212 412 218V300H0Z"/>',
 near:'<path d="M0 300V262C60 246 150 256 216 266S350 270 412 250V300Z"/>',
 tree:()=>acacia(94,262,1.12)+acacia(372,226,.42),
 beasts:()=>beast('Giraffa tippelskirchi',196,150,104,118)+beast('Loxodonta africana',302,208,74,58)},
caribbean:{sun:[288,92,40],
 far:'<path d="M126 190C132 150 146 138 166 138S196 152 202 176C208 128 226 104 254 104S298 130 302 172C312 140 330 126 350 126S392 146 398 190Z"/>',
 mid:'<path d="M0 184H412V300H0Z"/>',mid2:'<path d="M0 222C60 214 120 228 190 220S330 226 412 216V230C330 240 260 230 190 234S60 230 0 238Z"/>',
 near:'<path d="M0 300V232C60 226 120 240 170 262 214 280 300 284 412 268V300Z"/>',near2:'<path d="M0 300V262C70 256 120 270 160 300Z"/>',
 tree:()=>palm(56,254,1.02)+palm(126,262,.72,-1),
 beasts:()=>beast('Pelecanus occidentalis',228,132,92,48)+beast('Eretmochelys imbricata',300,226,40,44)}};
/* layers reached so far, 0–6: 1 sky, 2 horizon, 3 landscape, 4 foreground, 5 trees, 6 animals. What is still to come is a pale shape with a dashed edge. */
function poster(reg,n=6,o={}){const s=SCENE[reg]||SCENE.mediterranean_europe;const an=k=>o.fresh==k?' class="fresh"':'';const g=(k,c,a,e='')=>n>=k?`<g${an(k)} fill="var(${c})">${a}${e}</g>`:`<g class="gh">${a}</g>`;const[x,y,r]=s.sun;
 return`<svg class="post" viewBox="0 0 412 300" preserveAspectRatio="${o.par||'xMidYMax slice'}" aria-hidden="true">${n>=1?`<g${an(1)}><rect y="-300" width="412" height="600" fill="var(--k)"/><circle cx="${x}" cy="${y}" r="${r}" fill="var(--s)"/></g>`:`<circle class="gh" cx="${x}" cy="${y}" r="${r}"/>`}
 ${g(2,'--a',s.far,s.far2?`<g fill="var(--snow)">${s.far2}</g>`:'')}${g(3,'--b',s.mid,`<g fill="var(--b2)">${s.mid2}</g>`)}${g(4,'--c',s.near,s.near2?`<g fill="var(--e)">${s.near2}</g>`:'')}${g(5,'--d',s.tree())}${n>=6?`<g${an(6)}>${s.beasts()}</g>`:''}</svg>`}
/* rank emblem: each rank adds one thing to the same small landscape */
const RKC=[['#f9dd94','#db5a2e'],['#f6c76a','#c4441c'],['#bfe0cf','#e98a2b'],['#f2b58a','#a8330f'],['#1e7a78','#f8c64e'],['#5b2a45','#f08a3c'],['#3a1838','#f8c64e']];
function rank(l,o={}){const id='r'+(++UID),[sk,su]=RKC[l],y=62-l*5.500;return`<svg class="rk" viewBox="0 0 100 100" aria-hidden="true"><defs><clipPath id="${id}"><circle cx="50" cy="50" r="${o.frac!=null?41:48}"/></clipPath></defs><g clip-path="url(#${id})"><rect width="100" height="100" fill="${sk}"/>${l>5?`<g stroke="${su}" stroke-width="2.600">${[...Array(16)].map((_,i)=>{const a=i*Math.PI/8;return`<path d="M${f1(50+20*Math.cos(a))} ${f1(y+20*Math.sin(a))}L${f1(50+27*Math.cos(a))} ${f1(y+27*Math.sin(a))}"/>`}).join('')}</g>`:''}<circle cx="50" cy="${y}" r="15" fill="${su}"/>
 ${l>2?`<path d="M0 74L24 42 38 58 58 34 82 62 100 50V100H0Z" fill="${l>4?'#8a3f58':'#61365a'}"/><path d="M58 34L67 45 60 43 55 48 50 43Z" fill="#fff1c9"/>`:''}
 ${l>0?'<path d="M0 72C20 60 40 62 60 70S90 72 100 66V100H0Z" fill="#2a8a83"/>':''}<path d="M0 86C24 70 56 72 100 88V100H0Z" fill="#1c4c43"/>
 ${l>1?'<path d="M22 84C23 74 22 70 20 62H24C26 70 26 76 27 84Z" fill="#12352f"/><path d="M8 63C8 52 16 48 23 48S38 53 38 63C28 67 17 67 8 63Z" fill="#12352f"/>':''}${l>3?'<path d="M58 84L70 68 82 84Z" fill="#fff1c9"/><path d="M67 84L70 74 74 84Z" fill="#a8330f"/>':''}${l>4?`<path d="M62 24C67 19 71 20 74 24 77 20 81 19 86 24 81 22 77 24 74 28 71 24 67 22 62 24Z" fill="${l>5?'#fff1c9':'#f9dd94'}"/>`:''}</g>
 ${o.frac!=null?`<circle cx="50" cy="50" r="46.500" fill="none" stroke="var(--ln)" stroke-width="5"/>${o.frac?`<circle cx="50" cy="50" r="46.500" fill="none" stroke="var(--ri)" stroke-width="5" stroke-linecap="round" pathLength="100" stroke-dasharray="${f1(Math.max(2,o.frac*100))} 200" transform="rotate(-90 50 50)"/>`:''}`:''}</svg>`}
/* award badge: filled when earned, dashed while it is still to come */
const AWC={ess:'#1e7a78',ico:'#a8330f',ser:'#1c4c43',sea:'#db5a2e',grp:'#61365a',old:'#8a5a00'};
const AWP={ess:'<path d="M50 25l7.600 16.500 18 2-13.400 12.300 3.700 17.700L50 64.600 34.100 73.500l3.700-17.700L24.400 43.500l18-2z"/>',ico:'<circle cx="64" cy="36" r="8"/><path d="M20 70L42 32 56 54 62 46 80 70Z"/>',ser:'<rect x="29" y="27" width="18" height="21" rx="3"/><rect x="53" y="27" width="18" height="21" rx="3"/><rect x="29" y="54" width="18" height="21" rx="3"/><rect x="53" y="54" width="18" height="21" rx="3"/>',sea:'<path d="M48 48V24A26 26 0 0 0 22 48Z"/><path d="M52 48V24A26 26 0 0 1 78 48Z" opacity=".72"/><path d="M52 52V78A26 26 0 0 0 78 52Z"/><path d="M48 52V78A26 26 0 0 1 22 52Z" opacity=".72"/>',grp:'<circle cx="50" cy="29" r="9"/><circle cx="71" cy="44" r="9"/><circle cx="63" cy="68" r="9"/><circle cx="37" cy="68" r="9"/><circle cx="29" cy="44" r="9"/>',old:'<path d="M50 76C30 62 24 52 24 42A13 13 0 0 1 50 38 13 13 0 0 1 76 42C76 52 70 62 50 76Z"/>'};
const badge=(k,on)=>`<svg class="bdg ${on?'on':''}" viewBox="0 0 100 100" aria-hidden="true"><circle cx="50" cy="50" r="46" ${on?`fill="${AWC[k]}"`:'fill="none" stroke="currentColor" stroke-width="2" stroke-dasharray="6 5"'}/><g fill="${on?'#fff1c9':'currentColor'}" ${on?'':'opacity=".55"'}>${AWP[k]}</g></svg>`;

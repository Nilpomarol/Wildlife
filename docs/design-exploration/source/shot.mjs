// node shot.mjs name|hash|w|h[|js] ...   saves PNGs in <temp folder>/wildlife-prototype/shots
import {spawn} from 'node:child_process';import fs from 'node:fs';
import {tmpdir} from 'node:os';
// Needs Google Chrome. Set CHROME if it is installed somewhere else.
const CHROME=process.env.CHROME||'C:/Program Files/Google/Chrome/Application/chrome.exe';
const SP=tmpdir().replaceAll('\\','/')+'/wildlife-prototype',port=9300+Math.floor(Math.random()*500);
fs.mkdirSync(SP+'/shots',{recursive:true});
const prof=fs.mkdtempSync(SP+'/shot-'); // its own profile, so several can run at once
const ch=spawn(CHROME,['--headless=new','--disable-gpu','--hide-scrollbars',`--remote-debugging-port=${port}`,`--user-data-dir=${prof}`,'about:blank'],{stdio:'ignore'});
const sl=ms=>new Promise(r=>setTimeout(r,ms));const base=`http://127.0.0.1:${port}`;
for(let i=0;i<60;i++){try{await fetch(base+'/json/version');break}catch{await sl(200)}}
const FILE=new URL('../wildlife-album-matur.html',import.meta.url).href;
async function one(a){const[name,hash,w,h,js]=a.split('|');const t=await(await fetch(base+'/json/new?about:blank',{method:'PUT'})).json();const ws=new WebSocket(t.webSocketDebuggerUrl);await new Promise(r=>ws.onopen=r);let id=0;const P={},er=[];
 ws.onmessage=e=>{const m=JSON.parse(e.data);if(m.id)P[m.id]?.(m.result||m.error);if(m.method=='Runtime.exceptionThrown')er.push(m.params.exceptionDetails.exception?.description?.slice(0,300));if(m.method=='Runtime.consoleAPICalled')er.push(m.params.args.map(x=>x.value).join(' '))};
 const s=(method,params={})=>new Promise(r=>{P[++id]=r;ws.send(JSON.stringify({id,method,params}))});const ev=async x=>(await s('Runtime.evaluate',{expression:x,awaitPromise:true,returnByValue:true})).result?.value;
 await s('Runtime.enable');await s('Page.enable');await s('Emulation.setDeviceMetricsOverride',{width:+w,height:+h,deviceScaleFactor:1,mobile:false});await s('Page.navigate',{url:name.startsWith('@')?hash:FILE+'#shot=1&'+hash});for(let i=0;i<40;i++){if(await ev("document.readyState==\"complete\""))break;await sl(250)}let r;if(js){r=await ev(js);await sl(300)}
 for(let i=0;i<40;i++){if(await ev(`document.readyState=='complete'&&document.fonts.ready.then(()=>document.images.length>0||!document.querySelector('.phone'))`))break;await sl(250)}let left;for(let i=0;i<40;i++){left=await ev(`[...document.images].filter(i=>{const b=i.getBoundingClientRect();return !i.complete&&b.width&&b.top<innerHeight+50&&b.bottom>-50&&b.left<innerWidth&&b.right>0}).length+[...document.images].filter(i=>i.complete&&!i.naturalWidth&&!i.classList.contains('bad')).length`);if(!left)break;await sl(300)}await ev(`Promise.race([Promise.all([...document.images].filter(i=>i.complete&&i.naturalWidth).map(i=>i.decode().catch(()=>0))),new Promise(r=>setTimeout(r,4000))]).then(()=>1)`);await sl(1500);
 const bad=await ev(`[...document.images].filter(i=>i.complete&&!i.naturalWidth).length`);const d=await s('Page.captureScreenshot',{format:'png'});fs.writeFileSync(`${SP}/shots/${name.replace('@','')}.png`,Buffer.from(d.data,'base64'));console.log(name,'waiting',left,'broken',bad,r===undefined?'':JSON.stringify(r),er.length?er.slice(0,4):'')}
await Promise.race([Promise.all(process.argv.slice(2).map(one)),sl(28000).then(()=>console.log('TIMEOUT'))]);ch.kill();await sl(300);try{fs.rmSync(prof,{recursive:true,force:true,maxRetries:3})}catch{}process.exit(0);

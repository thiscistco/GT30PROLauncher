import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for(const reduced of [false,true]) {
  const p=await b.newPage();await p.setViewport({width:1280,height:1000});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:reduced?'reduce':'no-preference'}]);
  const errors=[];p.on('pageerror',e=>errors.push(e.message));await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});await p.click('#tabSuper');
  async function frame(sel){return (await p.$(sel)).contentFrame();}
  async function dims(sel){let f=await frame(sel),r=await p.$eval(sel,e=>{let r=e.getBoundingClientRect();return {x:r.left,y:r.top,w:r.width}}),v=await f.evaluate(()=>({w:innerWidth,h:innerHeight}));return {f,r,v,k:r.w/v.w};}
  async function centerClick(sel,target){let {f,r,k}=await dims(sel),q=await f.$eval(target,e=>{let q=e.getBoundingClientRect();return {x:q.left+q.width/2,y:q.top+q.height/2}});await p.mouse.click(r.x+q.x*k,r.y+q.y*k);}
  async function swipe(sel,start,end){let {r,k}=await dims(sel);await p.mouse.move(r.x+start[0]*k,r.y+start[1]*k);await p.mouse.down();await p.mouse.move(r.x+end[0]*k,r.y+end[1]*k,{steps:5});await p.mouse.up();}
  async function input(sel,input){await centerClick(sel,input);await p.keyboard.type('cari 123');let f=await frame(sel);assert.equal(await f.$eval(input,e=>e.value),'cari 123');await p.keyboard.down('Control');await p.keyboard.press('KeyA');await p.keyboard.up('Control');await p.keyboard.press('Backspace');assert.equal(await f.$eval(input,e=>e.value),'');}
  async function alignedAnimation(f,name){
   const positions=await f.evaluate(name=>{
    const parts=document.getAnimations().filter(a=>a.animationName===name),el=document.querySelector('.page-switch');
    if(parts.length!==2)return null;parts.forEach(a=>a.pause());return [0,60,120,180,240].map(t=>{parts.forEach(a=>a.currentTime=t);let r=el.getBoundingClientRect(),knob=getComputedStyle(el,'::before'),dot=getComputedStyle(el,'::after'),center=s=>r.left+parseFloat(s.left)+parseFloat(s.width)/2+new DOMMatrix(s.transform).m41;return [center(knob),center(dot),...[.25,.75].map(x=>document.elementFromPoint(r.left+r.width*x,r.top+r.height/2)?.closest('.page-switch-item')?.getAttribute('aria-label'))];});
   },name);assert(positions,`${name} animations exist`);for(const [a,b,left,right] of positions){assert(Math.abs(a-b)<.05,JSON.stringify(positions));assert.equal(left,'App Drawer');assert.equal(right,'Super App');}
  }
  const initialFrame=await frame('#superSharedFrame');await initialFrame.focus('#openAppDrawer');assert.equal(await initialFrame.evaluate(()=>document.activeElement.getAttribute('aria-label')),'App Drawer');await p.keyboard.press('Enter');await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);await initialFrame.focus('#openSuperApp');assert.equal(await initialFrame.evaluate(()=>document.activeElement.getAttribute('aria-label')),'Super App');await p.keyboard.press('Enter');await p.waitForFunction(()=>!document.querySelector('#superPage').hidden);
  await input('#superSharedFrame','#superSearchInput');await centerClick('#superSharedFrame','#superSearchInput');await p.keyboard.type('tetap');
  let {v}=await dims('#superSharedFrame');await swipe('#superSharedFrame',[v.w*.65,v.h*.5],[v.w*.35,v.h*.5]);await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);
  const df=await frame('#superSharedFrame');assert.equal(await df.evaluate(()=>getComputedStyle(document.querySelector('.page-switch'),'::before').animationName),reduced?'none':'to-drawer');
  if(!reduced) { await alignedAnimation(df,'to-drawer');const motion=await df.evaluate(()=>{let a=document.getAnimations().find(a=>a.animationName==='to-drawer'),el=document.querySelector('.page-switch');if(!a)return null;a.pause();return [0,120,240].map(t=>{a.currentTime=t;return new DOMMatrix(getComputedStyle(el,'::before').transform).m41;});});assert(motion && Math.abs(motion[0]-15*96/25.4)<.03 && motion[0]>motion[1] && motion[1]>motion[2] && motion[2]===0,JSON.stringify(motion)); }
  assert.equal(await p.$eval('#drawerPage',e=>e.getAnimations().length),0,'no page animation');assert.equal(await df.$eval('#superSearchInput',e=>e.value),'tetap','search remains in the same DOM across switch');await centerClick('#superSharedFrame','#superSearchInput');await p.keyboard.down('Control');await p.keyboard.press('KeyA');await p.keyboard.up('Control');await p.keyboard.press('Backspace');await input('#superSharedFrame','#superSearchInput');await centerClick('#superSharedFrame','#superSearchInput');await p.keyboard.type('tetap');
  ({v}=await dims('#superSharedFrame'));await swipe('#superSharedFrame',[v.w*.35,v.h*.5],[v.w*.65,v.h*.5]);await p.waitForFunction(()=>!document.querySelector('#superPage').hidden);
  const sf=await frame('#superSharedFrame');assert.equal(await sf.$eval('#superSearchInput',e=>e.value),'tetap');assert.equal(await sf.evaluate(()=>getComputedStyle(document.querySelector('.page-switch'),'::before').animationName),reduced?'none':'to-super');if(!reduced)await alignedAnimation(sf,'to-super');assert.equal(await p.$eval('#superPage',e=>e.getAnimations().length),0,'no page animation');
  ({v}=await dims('#superSharedFrame'));await swipe('#superSharedFrame',[v.w*.65,v.h*.5],[v.w*.50,v.h*.7]);assert(await p.$eval('#drawerPage',e=>e.hidden),'diagonal gesture ignored');
  await centerClick('#superSharedFrame','#openAppDrawer');await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);
  ({v}=await dims('#superSharedFrame'));await swipe('#superSharedFrame',[v.w-2,v.h*.5],[v.w-100,v.h*.5]);await p.waitForFunction(()=>!document.querySelector('#superPage').hidden);
  assert.deepEqual(errors,[]);await p.close();
 }
 console.log('Actual clicks, search input, directional swipes, edge back, reduced motion and switch-only animation OK');
} finally {await b.close();}

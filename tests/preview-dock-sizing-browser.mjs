import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for(const width of [320,1280]) for(const zoom of [50,100]) for(const theme of ['light','dark']) {
  const p=await browser.newPage();await p.setViewport({width,height:1000});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  const errors=[];p.on('pageerror',e=>errors.push(e.message));await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});
  if(zoom===100)await p.click('#deviceZoomReset');await p.click('#tabSuper');
  await p.$eval('.phone-viewport',e=>{e.scrollLeft=0;});
  await p.evaluate(t=>{document.querySelector('#superPage').dataset.theme=t;document.querySelector('#drawerPage').dataset.theme=t;},theme);
  const frame=await(await p.$('#superSharedFrame')).contentFrame();await frame.waitForFunction(t=>location.hash.startsWith('#'+t+'-'),{},theme);
  const settings=await frame.evaluate(()=>{let a=document.querySelector('.page-switch'),b=document.querySelector('.dock-settings'),r=a.getBoundingClientRect(),s=b.getBoundingClientRect();return {gap:s.left-r.right,roundA:getComputedStyle(a).borderRadius,roundB:getComputedStyle(b).borderRadius,width:r.width,search:getComputedStyle(document.querySelector('.search-field')).height,searchRound:getComputedStyle(document.querySelector('.search-field')).borderRadius,buttons:[...a.querySelectorAll('.page-switch-item')].filter(e=>e.getClientRects().length).map(e=>[getComputedStyle(e).width,getComputedStyle(e).height]),buttonB:[getComputedStyle(b).width,getComputedStyle(b).height]};});
  let screenRatio=await p.$eval('.screen',e=>parseFloat(getComputedStyle(e).borderTopLeftRadius)/parseFloat(getComputedStyle(e).width));
  assert(Math.abs(parseFloat(settings.roundA)/48-screenRatio)<.0002,'controls follow estimated screen rounding');
  assert.equal(settings.width,96);assert.equal(settings.search,"48px");assert.equal(settings.roundA,settings.searchRound);for(const a of [...settings.buttons,settings.buttonB])assert.deepEqual(a,["48px","48px"]);assert(Math.abs(parseFloat(settings.roundA)-48*8.4/70.66972)<.02);assert(Math.abs(settings.gap-(8+96/25.4))<.05,JSON.stringify(settings));assert.equal(settings.roundA,settings.roundB);
  async function click(sel){let fr=await p.$eval('#superSharedFrame',e=>{let r=e.getBoundingClientRect();return {x:r.left,y:r.top,w:r.width}});let q=await frame.$eval(sel,e=>{let r=e.getBoundingClientRect();return {x:r.left+r.width/2,y:r.top+r.height/2,w:innerWidth}});await p.mouse.click(fr.x+q.x*fr.w/q.w,fr.y+q.y*fr.w/q.w);}
  for(const mode of ['super','drawer']) {
   if(mode==='drawer'){await p.$eval('.phone-viewport',e=>{e.scrollLeft=0});await click('#openAppDrawer');await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);}
   let size=await p.$eval('#appVoiceFab',e=>({w:parseFloat(getComputedStyle(e).width),h:parseFloat(getComputedStyle(e).height),radius:parseFloat(getComputedStyle(e).borderTopLeftRadius)}));assert(Math.abs(size.w-76)<.1 && Math.abs(size.h-size.w)<.1,JSON.stringify(size));assert(Math.abs(size.radius/size.w-screenRatio)<.0002,JSON.stringify(size));
   await p.click('#appVoiceFab');let g=await p.evaluate(()=>{let r=s=>document.querySelector(s).getBoundingClientRect();let screen=r('.screen'),fab=r('#appVoiceFab'),panel=r('#voiceReview'),cancel=r('#voiceCancel'),text=r('#voiceTranscript');return {screen:screen.toJSON(),fab:fab.toJSON(),panel:panel.toJSON(),cancel:cancel.toJSON(),text:text.toJSON()};});
   assert(Math.abs((g.panel.x+g.panel.width/2)-(g.fab.x+g.fab.width/2))<.3,JSON.stringify(g));assert(Math.abs(g.cancel.width-g.fab.width)<.2 && Math.abs(g.cancel.height-g.fab.height)<.2,JSON.stringify(g));assert(g.panel.left>=g.screen.left-.3 && g.panel.right<=g.screen.right+.3 && g.text.right<=g.panel.left+.2,JSON.stringify(g));
   await p.click('#voiceCancel');assert(await p.$eval('#voiceReview',e=>e.hidden));
  }
  await p.click('#tabHome');await p.$eval('#clockLed',e=>e.scrollIntoView({block:'center'}));await p.click('#clockLed');let other=await p.$eval('#appVoiceFab',e=>parseFloat(getComputedStyle(e).width));assert(Math.abs(other-10*96/25.4)<.1,'other modules unchanged');
  assert.deepEqual(errors,[]);await p.close();
 }
 console.log('Screen-proportional corners, 48px square icons, 1mm gap and 76px voice at 50%/100%');
} finally {await browser.close();}

import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
const near=(a,b,t=.12)=>assert(Math.abs(a-b)<t,`${a} vs ${b}`);
try {
 for(const width of [320,1280])for(const theme of ['light','dark'])for(const zoom of [.25,.5,1,2]) {
  const p=await b.newPage();await p.setViewport({width,height:1100});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});await p.click('#tabSuper');await p.evaluate(({theme,zoom})=>{document.documentElement.style.setProperty('--preview-zoom',zoom);document.querySelector('#superPage').dataset.theme=theme;document.querySelector('#drawerPage').dataset.theme=theme;},{theme,zoom});
  let f=await(await p.$('#superSharedFrame')).contentFrame();await f.waitForFunction(t=>location.hash.startsWith('#'+t),{},theme);
  for(const mode of ['super','drawer']) {
   if(mode==='drawer'){await f.evaluate(()=>document.querySelector('#openAppDrawer').click());await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);}
   let g=await p.$eval('#appVoiceFab',el=>{const s=getComputedStyle(el),p=getComputedStyle(el,'::before'),r=el.getBoundingClientRect(),screen=el.closest('.screen').getBoundingClientRect(),mm=parseFloat(getComputedStyle(document.querySelector('.preview-grid')).backgroundSize)/10;return {width:parseFloat(s.width),height:parseFloat(s.height),left:parseFloat(p.left),top:parseFloat(p.top),w:parseFloat(p.width),h:parseFloat(p.height),borderLeft:parseFloat(s.borderLeftWidth),borderTop:parseFloat(s.borderTopWidth),radius:p.borderRadius,color:p.borderTopColor,content:p.content,events:p.pointerEvents,mm,screenWidth:screen.width,zoom:r.width/parseFloat(s.width)};});
   assert.equal(g.content,'""');assert.equal(g.events,'none');assert.equal(g.radius,'50%');assert.equal(g.color,theme==='dark'?'rgb(116, 129, 141)':'rgb(137, 146, 159)');
   near(g.w-g.width,2.5*g.mm);near(g.h-g.height,2.5*g.mm);near(g.borderLeft+g.left,g.width/2);near(g.borderTop+g.top,g.height/2);near(g.mm, g.screenWidth/g.zoom/70.66972,.05);near(g.width,76);near(g.height,76);
   await p.$eval('#appVoiceFab',e=>e.scrollIntoView({block:'center'}));await p.click('#appVoiceFab');assert.equal(await p.$eval('#appVoiceFab',e=>getComputedStyle(e).opacity),'0');assert.equal(await p.$eval('#voiceReview',e=>e.hidden),false);await p.click('#voiceCancel');assert.equal(await p.$eval('#appVoiceFab',e=>getComputedStyle(e).opacity),'1');
  }
  await p.click('#tabHome');await p.$eval('#clockLed',e=>e.scrollIntoView({block:'center'}));await p.click('#clockLed');assert.equal(await p.$eval('#appVoiceFab',e=>getComputedStyle(e,'::before').content),'none');await p.close();
 }
 console.log('2.5 mm model voice frame remains concentric, non-interactive, themed and scoped across modes and zoom');
} finally {await b.close();}

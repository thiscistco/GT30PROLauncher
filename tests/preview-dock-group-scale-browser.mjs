import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const baseCss=await fs.readFile('preview/super-app.css','utf8');
const androidCss=await fs.readFile('preview/super-app-android.css','utf8');
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
const near=(a,b,t=.1)=>assert(Math.abs(a-b)<t,`${a} != ${b}`);
try {
 for(const platform of ['preview','android']) for(const width of [320,340,360,405,600]) for(const theme of ['light','dark']) for(const mode of ['super','drawer']) {
  const p=await browser.newPage();await p.setViewport({width,height:800,deviceScaleFactor:2.625});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.setRequestInterception(true);p.on('request',req=>{
   if(new URL(req.url()).pathname.endsWith('/super-app.css'))req.respond({status:200,contentType:'text/css',body:baseCss+(platform==='android'?'\n'+androidCss:'')});else req.continue();
  });
  await p.goto((process.env.PREVIEW_URL||'http://127.0.0.1:4173/')+`super-app.html#${theme}-${mode}-idle`,{waitUntil:'load'});
  const measure=async size=>{
   await p.evaluate(size=>document.documentElement.dataset.buttonSize=size,size);
   return await p.evaluate(()=>{
    const rect=e=>e.getBoundingClientRect().toJSON(), nav=document.querySelector('.page-switch'),settings=document.querySelector('.dock-settings'), group=document.querySelector('.shared-dock');
    const n=rect(nav),s=rect(settings),g=rect(group),scale=new DOMMatrix(getComputedStyle(group).transform).a;
    const hit=e=>{let r=e.getBoundingClientRect(),x=r.left+r.width/2,y=r.top+r.height/2;return document.elementFromPoint(x,y)?.closest('a')===e};
    const pseudo=parseFloat(getComputedStyle(settings,'::before').width)*scale;
    return {n,s,g,scale,gap:s.left-n.right,settingsTarget:pseudo,navHit:hit([...nav.querySelectorAll('a')].find(e=>e.getClientRects().length)),settingsHit:hit(settings)};
   });
  };
  const medium=await measure('medium');assert(medium.navHit && medium.settingsHit,`${platform} ${width} ${mode}`);
  for(const [size,requested] of [['small',.8],['medium',1],['large',1.1]]) {
   const a=await measure(size), scale=requested;
   near(a.scale,scale);near(a.gap,medium.gap*scale);near(a.n.width,medium.n.width*scale);near(a.s.width,medium.s.width*scale);
   near(a.g.left+a.g.width/2,medium.g.left+medium.g.width/2);near(a.g.top+a.g.height/2,medium.g.top+medium.g.height/2);
   assert(a.n.right<=a.s.left+.1,`${platform} ${width} ${mode} ${size}`);assert(a.settingsTarget>=47.9);
   // Native voice is a sibling, not in the WebView; model its independent
   // 76px centered-and-scaled bounds from the shared medium-size anchor.
   const voiceLeft=width-medium.g.left-76*(1+scale)/2;
   assert(a.s.right+width*(1.25/70.66972)<=voiceLeft+.15,`voice frame collision ${platform} ${width} ${mode} ${size}: ${a.s.right} > ${voiceLeft}`);
   assert(a.g.left>=-.1 && a.g.right<=width+.1,`group outside screen ${platform} ${width} ${size}`);
   assert(a.navHit && a.settingsHit,`hit testing ${platform} ${width} ${mode} ${size}`);
  }
  await p.close();
 }
 console.log('Dock gap follows its medium reference, group center stays fixed, and hit targets work in both themes and pages (preview + Android CSS)');
} finally { await browser.close(); }

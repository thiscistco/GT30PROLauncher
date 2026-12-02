import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
const near=(a,b,t=.5)=>assert(Math.abs(a-b)<t,`${a} vs ${b}`);
try {for(const width of [320,1280])for(const mode of ['super','drawer','farm']) {
 const p=await b.newPage(),errors=[];p.on('pageerror',e=>errors.push(e.message));await p.setViewport({width,height:1100});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});
 await p.click(mode==='farm'?'#tabFarmEditor':'#tabSuper');if(mode==='drawer'){let f=await(await p.$('#superSharedFrame')).contentFrame();await f.evaluate(()=>document.querySelector('#openAppDrawer').click());await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);}
 const root=mode==='farm'?'#farmEditor':'.stage';
 async function check(z){
  const g=await p.evaluate(root=>{let visual=document.querySelector(root+' .device-visual'),phone=visual.querySelector('.phone'),h=visual.querySelector('.ruler'),v=visual.querySelector('.ruler-vertical'),hr=visual.querySelector('.ruler-labels'),vr=visual.querySelector('.ruler-vertical-labels'),zoom=document.querySelector('#deviceZoomToolbar');let r=e=>e.getBoundingClientRect().toJSON();return {phone:r(phone),h:r(h),v:r(v),hl:[...hr.children].map(r),vl:[...vr.children].map(r),zoom:r(zoom),hiddenTools:document.querySelector('.preview-tools').getClientRects().length,contentWidth:document.documentElement.clientWidth,scrollWidth:document.documentElement.scrollWidth};},root);
  const mm=96/25.4*1.516*z;near(g.phone.width,75.8*mm);near(g.h.width,100*mm);near(g.h.height,2.25*mm);near(g.hl[1].left-g.hl[0].left,10*mm);near(g.vl[1].top-g.vl[0].top,10*mm);near(g.v.top,g.phone.top);near(g.v.bottom,g.phone.bottom);assert(g.v.right<=g.phone.left && g.h.top>=g.phone.bottom && g.zoom.bottom<=g.phone.top,JSON.stringify(g));assert.equal(g.hiddenTools,0);assert(g.scrollWidth<=g.contentWidth);assert(g.zoom.width<200);
 }
 await check(.5);await p.click('#deviceZoomOut');await check(.25);assert.equal(await p.$eval('#deviceZoomValue',e=>e.textContent),'25%');for(let i=0;i<3;i++)await p.click('#deviceZoomIn');await check(1);for(let i=0;i<4;i++)await p.click('#deviceZoomIn');await check(2);
 assert.equal(await p.$('#deviceZoomReset'),null);assert.equal(await p.$('#deviceToolbar'),null);assert.deepEqual(errors,[]);await p.close();
}console.log('Slim horizontal and left vertical rulers scale and stay anchored in every mode; no panels below device');}finally{await b.close()}

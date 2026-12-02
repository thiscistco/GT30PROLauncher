import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
const near=(a,b)=>assert(Math.abs(a-b)<.7,`${a} vs ${b}`);
try {for(const width of [320,1280]) {
 const p=await browser.newPage(),errors=[];p.on('pageerror',e=>errors.push(e.message));await p.setViewport({width,height:1000});await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});
 await p.evaluate(()=>localStorage.setItem('gt30-preview-device-calibration-v1',JSON.stringify({factor:1.4,dpr:devicePixelRatio})));await p.reload({waitUntil:'load'});
 const m=sel=>p.$eval(sel,e=>{let r=e.getBoundingClientRect();return [r.width,r.height]});
 assert.equal(await p.$eval('#deviceZoomValue',e=>e.textContent),'50%');assert.equal(await p.$('#deviceZoomReset'),null);assert.equal(await p.$('#deviceCalibration'),null);
 const half=await m('.stage .phone'),rule=await m('.stage .ruler');await p.click('#deviceZoomOut');assert.equal(await p.$eval('#deviceZoomValue',e=>e.textContent),'25%');assert(await p.$eval('#deviceZoomOut',e=>e.disabled));let quarter=await m('.stage .phone');near(quarter[0],half[0]/2);near((await m('.stage .ruler'))[0],rule[0]/2);
 await p.click('#deviceZoomIn');await p.click('#deviceZoomIn');await p.click('#deviceZoomIn');assert.equal(await p.$eval('#deviceZoomValue',e=>e.textContent),'100%');const full=await m('.stage .phone');near(full[0],half[0]*2);near(full[1],half[1]*2);
 await p.click('#tabSuper');near((await m('.stage .phone'))[0],full[0]);await p.click('#tabFarmEditor');near((await m('.farm-phone'))[0],full[0]);near((await m('.farm-phone'))[1],full[1]);assert(await p.$eval('#deviceZoomToolbar',e=>e.nextElementSibling?.id==='farmEditor'));
 for(let i=0;i<4;i++)await p.click('#deviceZoomIn');assert.equal(await p.$eval('#deviceZoomValue',e=>e.textContent),'200%');assert(await p.$eval('#deviceZoomIn',e=>e.disabled));near((await m('.farm-phone'))[0],full[0]*2);
 await p.click('#tabHome');if(width===320){assert(await p.$eval('.phone-viewport',e=>e.scrollWidth>e.clientWidth));await p.$eval('.phone-viewport',e=>{e.scrollLeft=160});assert(await p.$eval('.phone-viewport',e=>e.scrollLeft>0));}
 assert.equal((await p.evaluate(()=>JSON.parse(localStorage.getItem('gt30-preview-device-calibration-v1')))).factor,1.4);await p.reload({waitUntil:'load'});assert.equal(await p.$eval('#deviceZoomValue',e=>e.textContent),'50%');near((await m('.stage .phone'))[0],half[0]);assert.equal((await p.evaluate(()=>JSON.parse(localStorage.getItem('gt30-preview-device-calibration-v1')))).factor,1.4);assert.deepEqual(errors,[]);await p.close();
}console.log('Locked calibration, zoom 25–200%, both device modes and narrow scrolling OK');}finally{await browser.close();}

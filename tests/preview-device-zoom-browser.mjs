import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
const near=(a,b)=>assert(Math.abs(a-b)<.6,`${a} vs ${b}`);
try {
 for(const width of [320,1280]) {
  const p=await browser.newPage(), errors=[];p.on('pageerror',e=>errors.push(e.message));
  await p.setViewport({width,height:1000});await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});
  await p.evaluate(()=>localStorage.setItem('gt30-preview-device-calibration-v1',JSON.stringify({factor:1.4,dpr:devicePixelRatio})));
  await p.reload({waitUntil:'load'});
  const measure=selector=>p.$eval(selector,e=>{let r=e.getBoundingClientRect();return [r.width,r.height];});
  const half=await measure('.stage .phone'), ruler=await measure('.ruler');
  assert.equal(await p.$eval('#deviceZoomValue',e=>e.textContent),'50%');assert(await p.$eval('#deviceMeasured',e=>e.disabled));
  assert(await p.$eval('#deviceZoomOut',e=>e.disabled));
  await p.click('#tabSuper');near((await measure('.stage .phone'))[0],half[0]);assert.equal(await p.$eval('#deviceZoomValue',e=>e.textContent),'50%');
  await p.click('#tabFarmEditor');near((await measure('.farm-phone'))[0],half[0]);near((await measure('.farm-phone'))[1],half[1]);assert.equal(await p.$eval('#deviceZoomValue',e=>e.textContent),'50%');
  await p.click('#tabHome');await p.click('#deviceZoomReset');
  const home=await measure('.stage .phone');near(half[0],home[0]*.5);near(half[1],home[1]*.5);
  assert.equal(await p.$eval('#deviceZoomValue',e=>e.textContent),'100%');
  await p.click('#deviceZoomIn');assert.equal(await p.$eval('#deviceZoomValue',e=>e.textContent),'125%');
  let scaled=await measure('.stage .phone');near(scaled[0],home[0]*1.25);near(scaled[1],home[1]*1.25);
  assert(await p.$eval('#deviceMeasured',e=>e.disabled));assert(await p.$eval('#deviceMeasureDimension',e=>e.disabled));assert(await p.$eval('#deviceCalibrationReset',e=>e.disabled));
  assert(!(await p.$eval('#deviceZoomNotice',e=>e.hidden)));assert.deepEqual(await measure('.ruler'),ruler);
  await p.$eval('#deviceCalibration',e=>e.dispatchEvent(new Event('submit',{cancelable:true,bubbles:true})));
  assert.equal((await p.evaluate(()=>JSON.parse(localStorage.getItem('gt30-preview-device-calibration-v1')))).factor,1.4);
  await p.click('#tabSuper');scaled=await measure('.stage .phone');near(scaled[0],home[0]*1.25);
  await p.click('#tabFarmEditor');scaled=await measure('.farm-phone');near(scaled[0],home[0]*1.25);near(scaled[1],home[1]*1.25);
  assert(await p.$eval('#deviceToolbar',e=>e.previousElementSibling.id==='farmEditor'));
  await p.click('#deviceZoomReset');assert.equal(await p.$eval('#deviceZoomValue',e=>e.textContent),'100%');
  scaled=await measure('.farm-phone');near(scaled[0],home[0]);assert(!(await p.$eval('#deviceMeasured',e=>e.disabled)));
  await p.click('#tabHome');await p.click('#deviceZoomOut');await p.click('#deviceZoomOut');
  assert.equal(await p.$eval('#deviceZoomValue',e=>e.textContent),'50%');assert(await p.$eval('#deviceZoomOut',e=>e.disabled));
  scaled=await measure('.stage .phone');near(scaled[0],home[0]*.5);near(scaled[1],home[1]*.5);
  await p.$eval('#clockLed',e=>e.scrollIntoView({block:'center',inline:'center'}));await p.click('#clockLed');assert(!(await p.$eval('#clockPage',e=>e.hidden)));
  await p.keyboard.press('Escape');assert(await p.$eval('#clockPage',e=>e.hidden));
  await p.click('#deviceZoomReset');for(let i=0;i<4;i++) await p.click('#deviceZoomIn');
  assert.equal(await p.$eval('#deviceZoomValue',e=>e.textContent),'200%');assert(await p.$eval('#deviceZoomIn',e=>e.disabled));
  if(width===320) {assert(await p.$eval('.phone-viewport',e=>e.scrollWidth>e.clientWidth));await p.click('#deviceScrollRight');assert(await p.$eval('.phone-viewport',e=>e.scrollLeft>0));}
  assert.equal((await p.evaluate(()=>JSON.parse(localStorage.getItem('gt30-preview-device-calibration-v1')))).factor,1.4);
  await p.reload({waitUntil:'load'});assert.equal(await p.$eval('#deviceZoomValue',e=>e.textContent),'50%');near((await measure('.stage .phone'))[0],half[0]);assert.equal((await p.evaluate(()=>JSON.parse(localStorage.getItem('gt30-preview-device-calibration-v1')))).factor,1.4);
  await p.evaluate(()=>localStorage.removeItem('gt30-preview-device-calibration-v1'));assert.deepEqual(errors,[]);await p.close();
 }
 console.log('Preview zoom 50–200%, shared modes, scroll, 100% calibration isolation and reset OK');
} finally {await browser.close();}

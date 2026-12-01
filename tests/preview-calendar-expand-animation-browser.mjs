import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for(const date of ['2026-11-02','2026-11-16','2026-11-30']) {
  const p=await browser.newPage();await p.setViewport({width:390,height:900});await p.evaluateOnNewDocument(d=>{const D=Date;window.Date=class extends D{constructor(...a){super(...(a.length?a:[d+'T12:00:00']));}static now(){return new D(d+'T12:00:00').getTime();}};window.fetch=()=>Promise.reject(Error('offline'));},date);
  await p.goto(pathToFileURL(resolve('preview/index.html')).href);await p.click('#tabSuper');await p.click('#openCalendarModule');await p.waitForFunction(()=>document.getElementById('calendarHolidayStatus').textContent.includes('Pembaruan gagal'));
  const original=await p.$$eval('#calendarGrid .calendar-day',a=>a.map(e=>e.getAttribute('data-date')));await p.$eval('#calendarExpand',e=>e.click());assert.equal(await p.$eval('#calendarGrid',e=>e.getAttribute('aria-busy')),'true');
  assert.deepEqual(await p.$$eval('[data-calendar-staged-week]',a=>a.map(e=>e.getAttribute('data-date'))),original);await p.waitForFunction(()=>!document.getElementById('calendarGrid').hasAttribute('aria-busy'));
  const final=await p.$$eval('#calendarGrid .calendar-day',a=>a.map(e=>e.getAttribute('data-date')));assert.equal(final.length,42);assert.equal(final[0],'2026-10-26');assert.equal(final[41],'2026-12-06');
  const row=Math.floor((6+Number(date.slice(-2))-1)/7);await p.evaluate(()=>{window.removed=[];let grid=document.querySelector('#calendarGrid');window.collapseObserver=new MutationObserver(records=>records.forEach(rec=>rec.removedNodes.forEach(n=>{if(n.nodeType===1 && n.hasAttribute('data-calendar-row'))window.removed.push(Number(n.getAttribute('data-calendar-row')))})));window.collapseObserver.observe(grid,{childList:true});document.getElementById('calendarExpand').click();});
  assert.equal(await p.$eval('#calendarGrid',e=>e.getAttribute('aria-busy')),'true');assert.equal(await p.$eval('#calendarExpand',e=>e.getAttribute('aria-expanded')),'false');await p.waitForFunction(()=>!document.getElementById('calendarGrid').hasAttribute('aria-busy'));
  const removed=await p.evaluate(()=>{collapseObserver.disconnect();return [...new Set(window.removed)];});const order=[...Array(row).keys(),...Array.from({length:5-row},(_,i)=>5-i)];assert.deepEqual(removed.slice(0,order.length),order);assert.deepEqual(await p.$$eval('#calendarGrid .calendar-day',a=>a.map(e=>e.getAttribute('data-date'))),original);
  await p.$eval('#calendarExpand',e=>e.click());await p.$eval('#calendarExpand',e=>e.click());await p.waitForFunction(()=>!document.getElementById('calendarGrid').hasAttribute('aria-busy'));assert.equal(await p.$eval('#calendarExpand',e=>e.getAttribute('aria-expanded')),'false');
  await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await p.$eval('#calendarExpand',e=>e.click());assert.equal(await p.$eval('#calendarGrid',e=>e.hasAttribute('aria-busy')),false);assert.equal(await p.$$eval('#calendarGrid .calendar-day',a=>a.length),42);await p.$eval('#calendarExpand',e=>e.click());assert.equal(await p.$$eval('#calendarGrid .calendar-day',a=>a.length),7);
  await p.close();
 }
 console.log('Calendar expansion and reverse staged collapse, interruption and reduced motion OK');
} finally {await browser.close();}

import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 const p=await browser.newPage();await p.setViewport({width:390,height:844});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.evaluateOnNewDocument(()=>{const D=Date;window.Date=class extends D{constructor(...a){super(...(a.length?a:['2026-04-21T12:00:00']));}static now(){return new D('2026-04-21T12:00:00').getTime();}};window.fetch=()=>Promise.reject(Error('offline'));});
 await p.goto(pathToFileURL(resolve('preview/index.html')).href);await p.click('#tabSuper');await p.click('#openCalendarModule');await p.waitForFunction(()=>document.querySelector('#calendarHolidayStatus').textContent.includes('Pembaruan gagal'));
 for(const expanded of [false,true]) {
  if(expanded)await p.$eval('#calendarExpand',e=>e.click());
  for(const theme of ['light','dark']) {
   await p.evaluate(t=>document.querySelector('#calendarPage').dataset.theme=t,theme);
   const get=()=>p.evaluate(()=>{let date=document.querySelector('[data-date="2026-04-21"]'),root=document.querySelector('#calendarPage'),test=document.createElement('button');root.appendChild(test);let color=v=>{test.style.color='var('+v+')';return getComputedStyle(test).color};let result={color:getComputedStyle(date).color,shadow:getComputedStyle(date,'::before').boxShadow,red:color('--cal-weekend'),yellow:color('--cal-observe-date'),event:color('--cal-event-ring'),selected:date.classList.contains('selected'),label:date.getAttribute('aria-label')};test.remove();return result;});
   let a=await get();assert.equal(a.color,a.yellow);assert(a.selected);assert.match(a.label,/Peringatan/);assert(!a.shadow.includes(a.yellow)&&!a.shadow.includes(a.red)&&!a.shadow.includes(a.event));
   await p.$eval('[data-date="2026-04-21"]',e=>{e.classList.add('weekend','marker-event');});a=await get();assert.equal(a.color,a.yellow,'observance overrides weekend');assert(a.shadow.includes(a.event));assert(!a.shadow.includes(a.yellow)&&!a.shadow.includes(a.red));
   await p.$eval('[data-date="2026-04-21"]',e=>e.classList.add('holiday','marker-holiday'));a=await get();assert.equal(a.color,a.red,'holiday wins over observance');assert(a.shadow.includes(a.event));assert(!a.shadow.includes(a.red)&&!a.shadow.includes(a.yellow));
   await p.$eval('[data-date="2026-04-21"]',e=>e.click());
   if(expanded){let h=await p.$eval('[data-date="2026-04-03"]',e=>({color:getComputedStyle(e).color,shadow:getComputedStyle(e,'::before').boxShadow,label:e.getAttribute('aria-label')}));a=await get();assert.equal(h.color,a.red);assert(!h.shadow.includes(a.red));assert.match(h.label,/Libur nasional/);await p.$eval('[data-date="2026-04-03"]',e=>e.click());h=await p.$eval('[data-date="2026-04-03"]',e=>({color:getComputedStyle(e).color,shadow:getComputedStyle(e,'::before').boxShadow}));assert.equal(h.color,a.red);assert(!h.shadow.includes(a.red));await p.$eval('[data-date="2026-04-21"]',e=>e.click());}
  }
 }
 console.log('Calendar date colors replace holiday and observance outlines, with event ring and overlap priority in both themes');
}finally{await browser.close();}

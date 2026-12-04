import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox']});
try {
 for(const [date,first,last,total] of [['2026-11-16','2026-10-26','2026-12-06',42],['2024-02-29','2024-01-29','2024-03-03',35],['2027-01-01','2026-12-28','2027-01-31',35],['2100-12-31','2100-11-29','2101-01-02',35]]) {
  const p=await b.newPage();await p.setViewport({width:390,height:900});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.evaluateOnNewDocument(d=>{const D=Date;window.Date=class extends D{constructor(...a){super(...(a.length?a:[d+'T12:00:00']));}static now(){return new D(d+'T12:00:00').getTime();}};window.fetch=()=>Promise.reject(Error('offline'));},date);
  await p.goto(pathToFileURL(resolve('preview/index.html')).href);await p.click('#tabSuper');await p.click('#openCalendarModule');await p.waitForFunction(()=>document.querySelector('#calendarHolidayStatus').textContent.includes('Pembaruan gagal'));
  let week=await p.$$eval('#calendarGrid .calendar-day',a=>a.map(e=>({key:e.dataset.date,dim:e.classList.contains('outside-month'),opacity:getComputedStyle(e).opacity})));assert.equal(week.length,7);for(const d of week)assert.equal(d.dim,d.opacity==='0.58');
  await p.$eval('#calendarExpand',e=>e.click());const result=await p.evaluate(()=>{let grid=document.querySelector('#calendarGrid'),ds=[...grid.querySelectorAll('.calendar-day')],header=document.querySelector('.calendar-top').getBoundingClientRect(),detail=document.querySelector('.calendar-selected-heading').getBoundingClientRect(),card=document.querySelector('.calendar-card').getBoundingClientRect();return {dates:ds.map(e=>({key:e.dataset.date,dim:e.classList.contains('outside-month'),disabled:e.disabled,opacity:getComputedStyle(e).opacity})),header:header.bottom,detailTop:detail.top,detailBottom:detail.bottom,card:card.top,label:document.querySelector('#calendarDayLabel').textContent,selected:document.querySelector('#calendarSelected').textContent,legend:document.querySelector('.calendar-legend').textContent}});
  assert.equal(result.dates.length,total);assert.equal(result.dates[0].key,first);assert.equal(result.dates.at(-1).key,last);assert(result.header<=result.detailTop && result.detailBottom<=result.card);assert.equal(result.label,'Hari Ini');assert.match(result.legend,/kuning: peringatan/);
  for(let i=0;i<result.dates.length;i++){let d=result.dates[i];assert.equal(d.dim,d.key.slice(0,7)!==date.slice(0,7));assert.equal(d.opacity,d.dim?'0.58':'1');if(i)assert.equal((Date.parse(d.key)-Date.parse(result.dates[i-1].key))/86400000,1);assert.equal(d.disabled,d.key<'1900-01-01'||d.key>'2100-12-31');}
  if(date==='2026-11-16') {await p.$eval('[data-date="2026-10-31"]',e=>e.click());assert.equal(await p.$eval('#calendarMonthLabel',e=>e.textContent),'Oktober');assert.equal(await p.$eval('#calendarDayLabel',e=>e.textContent),'Tanggal Dipilih');assert.match(await p.$eval('#calendarSelected',e=>e.textContent),/^31 Oktober 2026$/);}
  await p.close();
 }
 console.log('Complete chronological month/week grids, boundaries, adjacent-date navigation, transparency and header label OK');
}finally{await b.close();}

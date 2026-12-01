import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for(const date of ['2026-11-30','2027-01-03']){
  const page=await browser.newPage();await page.setViewport({width:390,height:844});await page.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await page.evaluateOnNewDocument(d=>{const D=Date;window.Date=class extends D{constructor(...a){super(...(a.length?a:[d+'T12:00:00']));}static now(){return new D(d+'T12:00:00').getTime();}};window.fetch=()=>Promise.reject(Error('offline'));},date);
  await page.goto(pathToFileURL(resolve('preview/index.html')).href);await page.click('#tabSuper');await page.click('#openCalendarModule');await page.waitForFunction(()=>document.getElementById('calendarHolidayStatus').textContent.includes('Pembaruan gagal'));await page.click('#calendarExpand');
  for(const theme of ['light','dark']){
   await page.evaluate(theme=>document.getElementById('calendarPage').dataset.theme=theme,theme);
   const check=()=>page.evaluate(()=>{let root=document.getElementById('calendarPage'),today=document.querySelector('.calendar-day.today'),other=document.querySelector('.calendar-day.selected:not(.today)'),ref=document.createElement('button');root.appendChild(ref);function val(prop,variable){ref.style[prop]='var('+variable+')';return getComputedStyle(ref)[prop]};let state={selected:today.classList.contains('selected'),bg:getComputedStyle(today,'::before').backgroundColor,shadow:getComputedStyle(today,'::before').boxShadow,raised:val('boxShadow','--soft-raised'),inset:val('boxShadow','--soft-inset'),today:val('backgroundColor','--cal-today'),day:val('backgroundColor','--cal-day'),holiday:val('color','--cal-weekend'),yellow:val('color','--cal-observe-date'),event:val('color','--cal-event-ring'),other:other?{bg:getComputedStyle(other,'::before').backgroundColor,shadow:getComputedStyle(other,'::before').boxShadow}:null};ref.remove();return state;});
   let state=await check();assert(state.selected);assert.equal(state.bg,state.today);assert.notEqual(state.today,state.day);assert(state.shadow.endsWith(state.inset));
   await page.evaluate(()=>document.querySelector('.calendar-day.today').classList.add('marker-holiday','marker-observance','marker-event'));state=await check();assert(!state.shadow.includes(state.holiday) && !state.shadow.includes(state.yellow) && state.shadow.includes(state.event));assert(state.shadow.endsWith(state.inset));
   await page.evaluate(()=>document.querySelector('.calendar-day:not(.today):not(.outside-month)').click());state=await check();assert(!state.selected);assert.equal(state.bg,state.today);assert(state.shadow.endsWith(state.raised));assert.equal(state.other.bg,state.day);assert(state.other.shadow.endsWith(state.inset));
   await page.evaluate(()=>document.querySelector('.calendar-day.today').click());
  }
  await page.close();
 }
 console.log('Today darkens its plate; only selected dates are inset; colored markers preserved in both themes');
} finally {await browser.close();}

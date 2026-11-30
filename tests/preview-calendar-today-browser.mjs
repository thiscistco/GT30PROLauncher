// Today remains neutral and inset, including selected, weekends, and marked dates.
import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const m=process.env.PUPPETEER_MODULE;if(!m||!process.env.CHROME_BIN)throw Error('Set PUPPETEER_MODULE and CHROME_BIN');
const {default:puppeteer}=await import(m.startsWith('/')?pathToFileURL(m).href:m);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try{
 for(const [date,weekend] of [['2026-11-30',false],['2027-01-03',true]]){
  const page=await browser.newPage();await page.setViewport({width:390,height:844});
  await page.evaluateOnNewDocument(d=>{const D=Date;window.Date=class extends D{constructor(...a){super(...(a.length?a:[d+'T12:00:00']));}static now(){return new D(d+'T12:00:00').getTime();}}},date);
  await page.goto(pathToFileURL(resolve('preview/index.html')).href);await page.click('#tabSuper');await page.click('#openCalendarModule');await page.click('#calendarExpand');await page.waitForFunction(()=>!document.getElementById('calendarGrid').hasAttribute('aria-busy'));
  for(const theme of ['light','dark']){
   await page.evaluate(theme=>{document.getElementById('calendarPage').dataset.theme=theme},theme);
   const check=()=>page.evaluate(()=>{const root=document.getElementById('calendarPage'),today=document.querySelector('.calendar-day.today'),other=document.querySelector('.calendar-day.selected:not(.today)');const ref=document.createElement('i');ref.style.boxShadow='var(--soft-inset)';root.appendChild(ref);const shadow=getComputedStyle(ref).boxShadow;ref.style.color='var(--cal-weekend)';const weekend=getComputedStyle(ref).color;ref.style.color='var(--cal-text)';const ink=getComputedStyle(ref).color;ref.style.background='var(--cal-card)';const card=getComputedStyle(ref).backgroundColor;ref.remove();const style=getComputedStyle(today),plate=getComputedStyle(today,'::before');return {selected:today.classList.contains('selected'),color:style.color,background:plate.backgroundColor,shadow:plate.boxShadow,inset:shadow,weekend,ink,card,other:other?{background:getComputedStyle(other,'::before').backgroundColor,shadow:getComputedStyle(other,'::before').boxShadow}:null};});
   let state=await check();assert(state.selected);assert.equal(state.background,state.card);assert.equal(state.color,weekend?state.weekend:state.ink);assert(state.shadow.endsWith(state.inset),JSON.stringify(state));
   await page.evaluate(()=>{let t=document.querySelector('.calendar-day.today');t.classList.add('marker-holiday','marker-observance','marker-event');});
   state=await check();assert(state.shadow.endsWith(state.inset));assert(state.shadow.includes(state.weekend),'holiday marker preserved');
   await page.evaluate(()=>document.querySelector('.calendar-day:not(.today)').click());state=await check();assert(!state.selected);assert.equal(state.background,state.card);assert(state.shadow.endsWith(state.inset));assert(state.other&&state.other.background!==state.card);assert(!state.other.shadow.endsWith(state.inset));
   await page.evaluate(()=>document.querySelector('.calendar-day.today').click());
  }
  await page.close();
 }
 console.log('Today: neutral inset selected/unselected; weekend color and holiday markers preserved in both themes');
}finally{await browser.close()}

// Real browser regression for a six-week month and full-sized date hit targets.
import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
import {resolve} from 'node:path';
const m=process.env.PUPPETEER_MODULE;if(!m||!process.env.CHROME_BIN)throw Error('Set PUPPETEER_MODULE and CHROME_BIN');
const {default:puppeteer}=await import(m.startsWith('/')?pathToFileURL(m).href:m);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 const p=await b.newPage();await p.evaluateOnNewDocument(()=>{const RealDate=Date;window.Date=class extends RealDate {constructor(...a){super(...(a.length?a:['2026-11-30T12:00:00']));}static now(){return new RealDate('2026-11-30T12:00:00').getTime();}}});
 for(const [w,h] of [[320,720],[390,844],[1280,1000]]) {
  await p.setViewport({width:w,height:h});await p.goto(pathToFileURL(resolve('preview/index.html')).href);await p.click('#homeDate');await p.click('#calendarExpand');
  await p.waitForFunction(()=>!document.getElementById('calendarGrid').hasAttribute('aria-busy'));
  for(const theme of ['light','dark']) {
   const v=await p.evaluate(theme=>{const pg=document.getElementById('calendarPage');pg.dataset.theme=theme;pg.scrollTop=0;const grid=document.getElementById('calendarGrid'),buttons=[...grid.querySelectorAll('.calendar-day')],chosen=grid.querySelector('.selected'),rect=e=>{let x=e.getBoundingClientRect();return {left:x.left,right:x.right,top:x.top,bottom:x.bottom,width:x.width,height:x.height}};const plate=e=>{let s=getComputedStyle(e,'::before'),r=rect(e),zoom=parseFloat(getComputedStyle(document.querySelector('.phone-row')).zoom)||1,width=parseFloat(s.width)*zoom,height=parseFloat(s.height)*zoom;return {left:(r.left+r.right-width)/2,right:(r.left+r.right+width)/2,top:(r.top+r.bottom-height)/2,bottom:(r.top+r.bottom+height)/2,shadow:s.boxShadow}};let first=buttons.find(x=>x.textContent==='2'),second=buttons.find(x=>x.textContent==='3'),below=buttons.find(x=>x.textContent==='9');first.classList.add('marker-holiday','marker-observance','marker-event');return {count:buttons.length,grid:rect(grid),page:rect(pg),expand:rect(document.getElementById('calendarExpand')),first:plate(first),second:plate(second),below:plate(below),button:rect(first),selected:plate(chosen),outer:getComputedStyle(chosen).boxShadow};},theme);
   assert.equal(v.count,42);assert(v.first.right<v.second.left,JSON.stringify(v));assert(v.first.bottom<v.below.top,JSON.stringify(v));assert(v.expand.bottom<=v.page.bottom,JSON.stringify(v));assert(v.grid.left>=v.page.left&&v.grid.right<=v.page.right,JSON.stringify(v));assert(v.button.width>v.first.right-v.first.left);assert(v.first.shadow.includes('inset')&&v.first.shadow.includes('rgb'));assert.notEqual(v.selected.shadow,'none');assert.equal(v.outer,'none');
  }
  await p.click('.calendar-day:not(.selected)');assert.equal(await p.$$eval('.calendar-day.selected',a=>a.length),1);
 }
 console.log('Calendar date plates: six rows fit, gaps and raised marked/selected states in light and dark; date selection OK');
}finally{await b.close();}

// The information panel is anchored over the calendar and remains usable in week/month views.
import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const m=process.env.PUPPETEER_MODULE;if(!m||!process.env.CHROME_BIN)throw Error('Set PUPPETEER_MODULE and CHROME_BIN');const {default:puppeteer}=await import(m.startsWith('/')?pathToFileURL(m).href:m);const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 const p=await browser.newPage(),errors=[];p.on('pageerror',e=>errors.push(e.message));await p.evaluateOnNewDocument(()=>{const D=Date;window.Date=class extends D{constructor(...a){super(...(a.length?a:['2026-11-30T12:00:00']));}static now(){return new D('2026-11-30T12:00:00').getTime();}};window.fetch=()=>Promise.reject(new Error('offline test'));});
 for(const [w,h] of [[320,720],[390,844],[1280,1000]]){
  await p.setViewport({width:w,height:h});await p.goto(pathToFileURL(resolve('preview/index.html')).href);await p.click('#tabSuper');await p.click('#openCalendarModule');
  for(const mode of ['week','month']){
   if(mode==='month')await p.click('#calendarExpand');
   for(const theme of ['light','dark']){
    await p.evaluate(theme=>document.getElementById('calendarPage').dataset.theme=theme,theme);
    let v=await p.evaluate(()=>{let r=id=>document.getElementById(id).getBoundingClientRect().toJSON();let top=document.querySelector('.calendar-top').getBoundingClientRect(),t=document.querySelector('.calendar-day.today'),n=document.querySelector('.calendar-day:not(.today)'),s=e=>getComputedStyle(e,'::before');return {header:r('calendarInfoOpen'),back:r('calendarBack'),top:top.toJSON(),tw:parseFloat(s(t).width),th:parseFloat(s(t).height),nw:parseFloat(s(n).width),nh:parseFloat(s(n).height)};});
    assert(Math.abs(v.header.right-v.top.right)<.1&&Math.abs(v.header.top-v.back.top)<.1,JSON.stringify(v));assert(v.tw>=v.nw&&v.tw-v.nw<3&&v.th>=v.nh&&v.th-v.nh<3,JSON.stringify(v));
    await p.click('#calendarInfoOpen');v=await p.evaluate(()=>{let r=s=>document.querySelector(s).getBoundingClientRect().toJSON();let sc=document.querySelector('.calendar-info-scroll');return {card:r('.calendar-card'),overlay:r('#calendarInfoOverlay'),box:r('.calendar-info-box'),close:r('#calendarInfoClose'),sc:r('.calendar-info-scroll'),scrollHeight:sc.scrollHeight,clientHeight:sc.clientHeight,focus:document.activeElement.id,inert:document.getElementById('calendarBody').inert,agendaInert:document.getElementById('calendarAgenda').inert,expanded:document.getElementById('calendarInfoOpen').getAttribute('aria-expanded'),role:document.querySelector('.calendar-info-box').getAttribute('role')};});
    assert.equal(v.expanded,'true');assert(v.inert&&v.agendaInert);assert.equal(v.focus,'calendarInfoClose');assert.equal(v.role,'dialog');for(const edge of ['left','top','right','bottom'])assert(Math.abs(v.card[edge]-v.overlay[edge])<.1,JSON.stringify(v));assert(v.box.left>=v.card.left&&v.box.right<=v.card.right&&v.box.bottom<=v.card.bottom);assert(v.close.top>=v.box.top&&v.close.bottom<=v.box.bottom);assert(v.sc.height>5&&v.scrollHeight>=v.clientHeight);
    await p.keyboard.press('Escape');assert(await p.$eval('#calendarInfoOverlay',e=>e.hidden));assert.equal(await p.evaluate(()=>document.activeElement.id),'calendarInfoOpen');
    await p.click('#calendarInfoOpen');await p.click('#calendarBack');assert(await p.$eval('#calendarInfoOverlay',e=>e.hidden));assert(!(await p.$eval('#calendarPage',e=>e.hidden)));
    await p.click('#calendarInfoOpen');await p.evaluate(()=>document.getElementById('calendarInfoOverlay').click());assert(await p.$eval('#calendarInfoOverlay',e=>e.hidden));
   }
  }
  await p.click('#calendarInfoOpen');await p.waitForFunction(()=>!document.getElementById('calendarRefresh').disabled);await p.$eval('.calendar-info-scroll',e=>e.scrollTop=e.scrollHeight);await p.click('#calendarRefresh');await p.waitForFunction(()=>document.getElementById('calendarHolidayStatus').textContent.includes('Pembaruan gagal'));assert(!(await p.$eval('#calendarInfoOverlay',e=>e.hidden)));await p.click('#calendarInfoClose');
 }
 assert.deepEqual(errors,[]);console.log('Calendar info panel: header placement, both themes, week/month bounds, scroll, close, back, focus and refresh OK');
}finally{await browser.close()}

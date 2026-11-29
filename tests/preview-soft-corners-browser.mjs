import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const m=process.env.PUPPETEER_MODULE;if(!m||!process.env.CHROME_BIN) throw Error('Set PUPPETEER_MODULE and CHROME_BIN');
const {default:puppeteer}=await import(m.startsWith('/')?pathToFileURL(m).href:m);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-setuid-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 const p=await browser.newPage();
 for(const [w,h] of [[320,560],[600,900],[1100,1000]]) for(const theme of ['light','dark']) {
  await p.setViewport({width:w,height:h});await p.goto(pathToFileURL(resolve('preview/index.html')).href);await p.evaluate(()=>document.fonts.ready);
  const radius=async (selector,pseudo=null)=>p.evaluate(([s,ps])=>getComputedStyle(document.querySelector(s),ps).borderTopLeftRadius,[selector,pseudo]);
  const proportional=async(s,ps=null)=>assert.match(await radius(s,ps),/min\(25%, 11\.3\d+px\)/,`${s} ${theme} ${w}x${h}`);
  // Home stays untouched; the owned-page surfaces include icon, search and settings.
  const homeRadius=await radius('#clockLed');
  await p.evaluate(theme=>{document.querySelectorAll('[data-theme]').forEach(e=>e.dataset.theme=theme);document.getElementById('tabSuper').click()},theme);
  for(const s of ['#openClockModule','#superSearchField','#openSettingsModule']) await proportional(s);
  await p.evaluate(()=>document.getElementById('openSettingsModule').click());await proportional('#previewSettings label');
  await p.evaluate(()=>document.getElementById('superBack').click());
  await p.evaluate(()=>document.getElementById('openClockModule').click());
  for(const s of ['#clockHud','#clockBack','#previewWorld .world-city-row']) await proportional(s);
  await proportional('#previewCitiesButton','::before');
  for(const [tab,add,form,close,save] of [['alarm','previewAddAlarm','previewAlarmForm','previewAlarmClose','previewSaveAlarm'],['timer','previewTimerAdd','previewTimerForm','previewTimerClose','previewTimerSave']]) {
   await p.evaluate(([t,a])=>{document.querySelector(`[data-clock-tab=${t}]`).click();document.getElementById(a).click()},[tab,add]);
   await proportional('#'+form);await proportional('#'+close,'::before');await proportional('#'+save,'::before');
   const info=await p.evaluate(f=>{let sc=document.querySelector('#'+f+' .alarm-editor-scroll'),style=getComputedStyle(sc);return {border:style.borderTopColor,bg:style.backgroundColor,shadow:style.boxShadow};},form);
   assert.equal(info.border,'rgba(0, 0, 0, 0)');assert.equal(info.bg,'rgba(0, 0, 0, 0)');assert.equal(info.shadow,'none');
   await p.$eval('#'+form,e=>e.style.height='36mm');const scroll=await p.evaluate(f=>{let s=document.querySelector('#'+f+' .alarm-editor-scroll');s.scrollTop=s.scrollHeight;return [s.scrollHeight-s.clientHeight,s.scrollTop]},form);assert(scroll[0]>0 && scroll[1]>0,'editor still scrolls');
   await p.evaluate(id=>document.getElementById(id).click(),close);
  }
  assert.equal(await radius('#clockLed'),homeRadius,'home shape remains unchanged');
 }
 console.log('Responsive soft corners and borderless, scrollable alarm/timer editors OK');
} finally {await browser.close()}

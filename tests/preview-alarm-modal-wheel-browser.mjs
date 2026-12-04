// Run with PUPPETEER_MODULE and CHROME_BIN for real-browser interaction checks.
import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
import {resolve} from 'node:path';
const m=process.env.PUPPETEER_MODULE;
if(!m || !process.env.CHROME_BIN) throw new Error('Set PUPPETEER_MODULE and CHROME_BIN');
const {default:puppeteer}=await import(m.startsWith('/') ? pathToFileURL(m).href : m);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-setuid-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 const page=await browser.newPage();
 await page.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 for(const [width,height] of [[320,720],[600,900],[1100,1000]]) for(const theme of ['light','dark']) {
  await page.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await page.setViewport({width,height}); await page.goto(pathToFileURL(resolve('preview/index.html')).href); await page.evaluate(()=>document.fonts.ready);
  await page.evaluate(theme=>{document.getElementById('clockPage').dataset.theme=theme;document.getElementById('clockLed').click();document.querySelector('[data-clock-tab=alarm]').click();document.getElementById('previewAddAlarm').click();},theme);
  // The selected value stays central, and the preceding and following numbers
  // are centered on the clip edges, leaving exactly half of each glyph visible.
  const wheel=await page.evaluate(()=>{const result=[];for(const id of ['alarmHourWheel','alarmMinuteWheel']) {const e=document.getElementById(id),r=e.getBoundingClientRect(),prev=e.querySelector('.wheel-before'),current=e.querySelector('.wheel-value'),next=e.querySelector('.wheel-after'),p=prev.getBoundingClientRect(),c=current.getBoundingClientRect(),n=next.getBoundingClientRect();result.push({height:r.height,top:r.top,bottom:r.bottom,prevMid:(p.top+p.bottom)/2,curMid:(c.top+c.bottom)/2,nextMid:(n.top+n.bottom)/2,prev:prev.textContent,current:current.textContent,next:next.textContent,overflow:getComputedStyle(e).overflow});}return result;});
  for(const w of wheel){assert(Math.abs(w.prevMid-w.top)<.2 && Math.abs(w.nextMid-w.bottom)<.2,JSON.stringify(w));assert(Math.abs(w.curMid-(w.top+w.bottom)/2)<.2);assert.equal(w.overflow,'hidden');}
  assert.deepEqual(wheel.map(w=>[w.prev,w.current,w.next]),[['06','07','08'],['59','00','01']]);
  // Verify the visible inner edge of the recessed frame actually surrounds
  // both full clipped wheel viewports, not merely their central values.
  const frame=await page.evaluate(()=>{const container=document.querySelector('#previewAlarmForm .alarm-wheels'), r=container.getBoundingClientRect(), css=getComputedStyle(container,'::before'); return {top:r.top+parseFloat(css.top)+parseFloat(css.borderTopWidth), bottom:r.top+parseFloat(css.top)+parseFloat(css.height)-parseFloat(css.borderBottomWidth), shadow:css.boxShadow};});
  assert.match(frame.shadow,/inset/);
  for(const w of wheel) assert(w.top>=frame.top-.1 && w.bottom<=frame.bottom+.1,`clipped halves must remain inside frame: ${JSON.stringify({w,frame})}`);
  await page.focus('#alarmMinuteWheel');await page.keyboard.press('ArrowDown');
  assert.equal(await page.$eval('#alarmMinuteWheel',e=>e.getAttribute('aria-valuenow')),'59');
  assert.deepEqual(await page.$$eval('#alarmMinuteWheel span',es=>es.map(e=>e.textContent)),['58','59','00']);
  await page.focus('#alarmHourWheel');for(let i=0;i<8;i++) await page.keyboard.press('ArrowDown');
  assert.equal(await page.$eval('#alarmHourWheel',e=>e.getAttribute('aria-valuenow')),'23');
  assert.deepEqual(await page.$$eval('#alarmHourWheel span',es=>es.map(e=>e.textContent)),['22','23','00']);
  await page.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'no-preference'}]);
  await page.focus('#alarmMinuteWheel');await page.keyboard.press('ArrowUp');
  await page.waitForFunction(()=>!document.getElementById('alarmMinuteWheel')._frame,{timeout:2000});
  assert.deepEqual(await page.$$eval('#alarmMinuteWheel span',es=>es.map(e=>e.textContent)),['59','00','01'],'animated wheel wraps and restores neighbors');
  await page.click('#previewSaveAlarm');await page.click('.alarm-card-days');
  const box=await page.evaluate(()=>{const panel=document.getElementById('clockPanelScroll').getBoundingClientRect(),box=document.getElementById('previewAlarmInfo').getBoundingClientRect(),close=document.getElementById('previewAlarmInfoClose');return {panel:{l:panel.left,r:panel.right,t:panel.top,b:panel.bottom},box:{l:box.left,r:box.right,t:box.top,b:box.bottom},label:close.getAttribute('aria-label'),text:close.textContent.trim()};});
  assert(box.box.l>=box.panel.l-.1 && box.box.r<=box.panel.r+.1 && box.box.t>=box.panel.t-.1 && box.box.b<=box.panel.b+.1,JSON.stringify(box));
  assert.equal(box.text,'');assert.equal(box.label,'Tutup keterangan');
  await page.click('#previewAlarmInfoTitle');assert(!await page.$eval('#previewAlarmInfoOverlay',e=>e.hidden),'inside click keeps info open');
  // Actual pointer click in the HUD, outside the dialog box, closes only the info.
  const outside=await page.$eval('#previewAlarmInfoOverlay',e=>{let r=e.getBoundingClientRect();return {x:r.left+15,y:r.top+40}});await page.mouse.click(outside.x,outside.y);
  assert(await page.$eval('#previewAlarmInfoOverlay',e=>e.hidden));assert.equal(await page.$eval('#clockTitle',e=>e.textContent),'Alarm');
  await page.click('.alarm-card-days');await page.click('#previewAlarmInfoClose');assert(await page.$eval('#previewAlarmInfoOverlay',e=>e.hidden));
  // The floating voice button is also outside the info and must dismiss it,
  // not start a different action while the overlay is open.
  await page.click('.alarm-card-days');await page.$eval('#appVoiceFab',e=>e.scrollIntoView({block:'nearest'}));const voice=await page.$eval('#appVoiceFab',e=>{let r=e.getBoundingClientRect();return {x:(r.left+r.right)/2,y:(r.top+r.bottom)/2}});await page.mouse.click(voice.x,voice.y);assert(await page.$eval('#previewAlarmInfoOverlay',e=>e.hidden));
  await page.click('.alarm-delete');assert.equal(await page.$$('.alarm-card').then(x=>x.length),1);assert(!await page.$eval('#previewAlarmConfirmOverlay',e=>e.hidden));
  await page.click('#previewAlarmDeleteCancel');assert.equal(await page.$$('.alarm-card').then(x=>x.length),1,'cancel keeps alarm');
  await page.click('.alarm-delete');await page.keyboard.press('Escape');assert.equal(await page.$$('.alarm-card').then(x=>x.length),1,'escape cancels delete');
  // Editor deletion must ask as well; cancellation leaves the editor intact.
  await page.click('.alarm-card-time');await page.click('#previewEditorDelete');await page.click('#previewAlarmDeleteCancel');assert(!await page.$eval('#previewAlarmForm',e=>e.hidden));assert.equal(await page.$$('.alarm-card').then(x=>x.length),1);
  await page.click('#previewEditorDelete');await page.click('#previewAlarmDeleteConfirm');assert.equal(await page.$$('.alarm-card').then(x=>x.length),0,'confirmed editor deletion works');assert(await page.$eval('#previewAlarmForm',e=>e.hidden));
 }
 console.log('Chromium: bounded alarm details, outside/close dismissal, square delete, confirmation and clipped neighbor wheels');
} finally {await browser.close();}

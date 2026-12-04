// Real browser regression: PUPPETEER_MODULE=/path/to/puppeteer-core.js CHROME_BIN=/path/to/chromium node tests/preview-clock-card-browser.mjs
import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
import {resolve} from 'node:path';
const moduleName=process.env.PUPPETEER_MODULE;
if(!moduleName || !process.env.CHROME_BIN) throw new Error('Set PUPPETEER_MODULE and CHROME_BIN');
const {default:puppeteer}=await import(moduleName.startsWith('/') ? pathToFileURL(moduleName).href : moduleName);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-setuid-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 const page=await browser.newPage();
 for(const [width,height] of [[320,720],[1100,1000]]) for(const theme of ['light','dark']) {
  await page.setViewport({width,height,deviceScaleFactor:1});
  await page.goto(pathToFileURL(resolve('preview/index.html')).href,{waitUntil:'load'});await page.evaluate(()=>document.fonts.ready);
  await page.evaluate(theme=>{document.getElementById('clockPage').dataset.theme=theme;document.getElementById('clockLed').click();},theme);
  const world=await page.evaluate(()=>{
   const size=e=>{let r=e.getBoundingClientRect(),s=getComputedStyle(e);return {w:r.width,h:r.height,x:r.x,y:r.y,right:r.right,shadow:s.boxShadow,bg:s.backgroundColor,radius:s.borderRadius}};
   const back=document.getElementById('clockBack'), button=document.getElementById('previewCitiesButton'), icon=button.querySelector('.calendar-action-icon'), plate=getComputedStyle(button,'::before');
   return {back:size(back),button:size(button),plate:{w:parseFloat(plate.width)+parseFloat(plate.borderLeftWidth)+parseFloat(plate.borderRightWidth),h:parseFloat(plate.height)+parseFloat(plate.borderTopWidth)+parseFloat(plate.borderBottomWidth)},icon:size(icon),backIcon:size(back.querySelector('.calendar-action-icon')),hud:size(document.getElementById('clockHud')),city:size(document.querySelector('.world-city-row'))};
  });
  const near=(a,b,msg)=>assert(Math.abs(a-b)<.1,`${width} ${theme} ${msg}: ${a} vs ${b}`);
  near(world.button.w,world.back.w,'choose target width');near(world.plate.w,world.back.w,'choose visible width');near(world.plate.h,world.back.h,'choose visible height');near(world.icon.w,world.backIcon.w,'choose icon');near(world.button.right,world.hud.right,'choose right edge');
  await page.evaluate(()=>{document.querySelector('[data-clock-tab="alarm"]').click();document.getElementById('previewAddAlarm').click();document.querySelector('#previewAlarmDays input[value="1"]').click();document.getElementById('previewSaveAlarm').click();});
  const alarm=await page.evaluate(()=>{
   const size=e=>{let r=e.getBoundingClientRect(),s=getComputedStyle(e);return {w:r.width,h:r.height,x:r.x,y:r.y,right:r.right,shadow:s.boxShadow,bg:s.backgroundColor,radius:s.borderRadius}};
   const button=document.getElementById('previewAddAlarm'), plate=getComputedStyle(button,'::before'), card=document.querySelector('.alarm-card');
   return {button:size(button),plate:{w:parseFloat(plate.width)+parseFloat(plate.borderLeftWidth)+parseFloat(plate.borderRightWidth),h:parseFloat(plate.height)+parseFloat(plate.borderTopWidth)+parseFloat(plate.borderBottomWidth)},icon:size(button.querySelector('.calendar-action-icon')),card:size(card),hasDays:card.querySelector('.alarm-card-days')?.textContent,hasToggle:!!card.querySelector('[role=switch]'),hasDelete:!!card.querySelector('.alarm-delete')};
  });
  near(alarm.plate.w,world.back.w,'add visible width');near(alarm.plate.h,world.back.h,'add visible height');near(alarm.icon.w,world.backIcon.w,'add icon');near(alarm.button.right,world.hud.right,'add right edge');
  near(alarm.card.x,world.city.x,'card start x');near(alarm.card.y,world.city.y,'card start y');near(alarm.card.w,world.city.w,'card width');assert(world.city.h>=alarm.card.h-.2,'city may grow for a complete date');assert.equal(alarm.card.bg,world.city.bg);assert.equal(alarm.card.shadow,world.city.shadow);assert.equal(alarm.card.radius,world.city.radius);
  assert.equal(alarm.hasDays,'1 hari');assert(alarm.hasToggle && alarm.hasDelete);
  const details=await page.evaluate(()=>{const del=document.querySelector('.alarm-delete'),plate=getComputedStyle(del,'::before'),track=getComputedStyle(document.querySelector('.alarm-switch-track')); document.querySelector('.alarm-card-days').click(); return {w:parseFloat(plate.width),h:parseFloat(plate.height),trackW:parseFloat(track.width),trackH:parseFloat(track.height),open:!document.getElementById('previewAlarmInfoOverlay').hidden,countdown:document.getElementById('previewAlarmInfoCountdown').textContent,days:document.getElementById('previewAlarmInfoDays').textContent};});
  near(details.w,details.h,'delete plate is square');near(details.h,details.trackH,'delete plate height');assert(details.open);assert.match(details.countdown,/Jangka waktu sampai alarm berbunyi: Dalam/);assert.equal(details.days,'Pengulangan: Senin');await page.click('#previewAlarmInfoClose');
  await page.evaluate(()=>{document.querySelector('.alarm-card-switch input').click();document.querySelector('.alarm-card-days').click();});
  assert.match(await page.$eval('#previewAlarmInfoCountdown',e=>e.textContent),/Alarm tidak aktif/);await page.click('#previewAlarmInfoClose');
  // Simulate a narrow HUD. The frame remains the city's width; actions are
  // reachable by scrolling/focusing the content, not by widening the frame.
  const narrow=await page.evaluate(()=>{const panel=document.getElementById('clockPanelScroll');panel.style.width='30mm';const frame=document.querySelector('.alarm-card'), scroll=frame.querySelector('.alarm-card-scroll');const result={frame:frame.getBoundingClientRect().width,panel:panel.getBoundingClientRect().width,scroll:scroll.scrollWidth,client:scroll.clientWidth};frame.querySelector('.alarm-delete').focus();result.scrollLeft=scroll.scrollLeft;return result;});
  near(narrow.frame,narrow.panel,'narrow card width');assert(narrow.scroll>narrow.client,'narrow content scrolls');assert(narrow.scrollLeft>0,'focusing delete reveals it');
  await page.evaluate(()=>document.querySelector('.alarm-delete').click());assert.equal(await page.$$('.alarm-card').then(x=>x.length),1,'delete waits for confirmation');await page.click('#previewAlarmDeleteConfirm');assert.equal(await page.$$('.alarm-card').then(x=>x.length),0,'delete remains functional');
 }
 console.log('Chromium: equal header plates and city/alarm frames, actions and narrow scrolling in light/dark themes');
} finally { await browser.close(); }

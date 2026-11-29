// Run with PUPPETEER_MODULE and CHROME_BIN. Checks real layout and interactions.
import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
import {resolve} from 'node:path';
const m=process.env.PUPPETEER_MODULE;if(!m || !process.env.CHROME_BIN) throw new Error('Set PUPPETEER_MODULE and CHROME_BIN');
const {default:puppeteer}=await import(m.startsWith('/') ? pathToFileURL(m).href : m);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-setuid-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 const page=await browser.newPage();
 for(const [width,height] of [[320,720],[600,900],[1100,1000]]) for(const theme of ['light','dark']) {
  await page.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await page.setViewport({width,height});
  await page.goto(pathToFileURL(resolve('preview/index.html')).href);await page.evaluate(()=>{localStorage.removeItem('clock_timer_presets');localStorage.removeItem('clock_timer_selected');location.reload()});await page.waitForSelector('#clockLed');await page.evaluate(()=>document.fonts.ready);
  await page.evaluate(theme=>{document.getElementById('clockPage').dataset.theme=theme;document.getElementById('clockLed').click();document.querySelector('[data-clock-tab=alarm]').click();document.getElementById('previewAddAlarm').click();},theme);
  const alarmHeight=await page.$eval('#alarmHourWheel',e=>e.getBoundingClientRect().height);
  const measureFrame=async selector=>page.$eval(selector,e=>{const r=e.getBoundingClientRect(),css=getComputedStyle(e,'::before');return {height:parseFloat(css.height),top:r.top+parseFloat(css.top)+parseFloat(css.borderTopWidth),bottom:r.top+parseFloat(css.top)+parseFloat(css.height)-parseFloat(css.borderBottomWidth),shadow:css.boxShadow,background:css.backgroundColor,border:css.borderColor};});
  const alarmFrame=await measureFrame('#previewAlarmForm .alarm-wheels');
  // Synthetic pointer traces use identical distance and timing for both pages.
  const swipe=async (selector,start,end,duration,cancel=false)=>page.$eval(selector,(el,a,b,dt,cancel)=>{
   function send(type,y,t){let e=new MouseEvent(type,{clientY:y,bubbles:true});Object.defineProperty(e,'timeStamp',{value:t});el.dispatchEvent(e);}
   send('pointerdown',a,1000);send('pointermove',b,1000+dt);send(cancel?'pointercancel':'pointerup',b,1000+dt+20);
  },start,end,duration,cancel);
  await swipe('#alarmHourWheel',160,135,500);const alarmSlow=Number(await page.$eval('#alarmHourWheel',e=>e.getAttribute('aria-valuenow')))-7;
  await page.evaluate(()=>{document.getElementById('previewCancelAlarm').click();document.querySelector('[data-clock-tab=timer]').click();document.getElementById('previewTimerAdd').click();});
  const geometry=await page.evaluate(()=>['timerHourWheel','timerMinuteWheel','timerSecondWheel'].map(id=>{let e=document.getElementById(id),r=e.getBoundingClientRect(),a=e.querySelector('.wheel-before').getBoundingClientRect(),b=e.querySelector('.wheel-value').getBoundingClientRect(),c=e.querySelector('.wheel-after').getBoundingClientRect();return {height:r.height,top:r.top,bottom:r.bottom,prev:(a.top+a.bottom)/2,selected:(b.top+b.bottom)/2,next:(c.top+c.bottom)/2,overflow:getComputedStyle(e).overflow,text:[...e.querySelectorAll('span')].map(x=>x.textContent),max:e.getAttribute('aria-valuemax')};}));
  for(const g of geometry){assert(Math.abs(g.height-alarmHeight)<.1);assert(Math.abs(g.prev-g.top)<.2 && Math.abs(g.next-g.bottom)<.2 && Math.abs(g.selected-(g.top+g.bottom)/2)<.2);assert.equal(g.overflow,'hidden');}
  const timerFrame=await measureFrame('#clockPage .clock-wheel-scroll .alarm-wheels');
  assert(Math.abs(timerFrame.height-alarmFrame.height)<.1,'alarm and timer frames have the same height');
  assert.equal(timerFrame.shadow,alarmFrame.shadow);assert.equal(timerFrame.background,alarmFrame.background);assert.equal(timerFrame.border,alarmFrame.border);
  for(const g of geometry) assert(g.top>=timerFrame.top-.1 && g.bottom<=timerFrame.bottom+.1,`neighbor halves must stay inside timer frame: ${JSON.stringify({g,timerFrame})}`);
  assert.deepEqual(geometry.map(g=>g.text),[['999','00','01'],['59','00','01'],['59','00','01']]);assert.deepEqual(geometry.map(g=>g.max),['999','59','59']);
  // Keep the full three-wheel frame reachable in a narrower-than-usual HUD.
  const narrow=await page.evaluate(()=>{const scroll=document.querySelector('.clock-wheel-scroll');scroll.style.width='30mm';scroll.scrollLeft=scroll.scrollWidth;const r=scroll.getBoundingClientRect(),last=document.getElementById('timerSecondWheel').getBoundingClientRect();return {client:scroll.clientWidth,total:scroll.scrollWidth,left:scroll.scrollLeft,right:r.right,lastRight:last.right};});
  assert(narrow.total>narrow.client && narrow.left>0 && narrow.lastRight<=narrow.right+.1,JSON.stringify(narrow));
  await page.$eval('.clock-wheel-scroll',e=>{e.style.width='';e.scrollLeft=0});
  await swipe('#timerHourWheel',160,135,500);assert.equal(Number(await page.$eval('#timerHours',e=>e.value)),alarmSlow,'slow swipe matches alarm');
  // Shared long-drag backtracking and cancellation do not lose a draft value.
  const before=await page.$eval('#timerHours',e=>Number(e.value));await swipe('#timerHourWheel',200,120,500,true);assert.equal(await page.$eval('#timerHours',e=>Number(e.value)),before);
  // Test faster fling against the alarm using the same pointer sequence.
  await page.evaluate(()=>{document.querySelector('[data-clock-tab=alarm]').click();document.getElementById('previewAddAlarm').click();});
  await swipe('#alarmHourWheel',160,135,40);const alarmFast=Number(await page.$eval('#alarmHourWheel',e=>e.getAttribute('aria-valuenow')))-7;
  await page.evaluate(()=>{document.getElementById('previewCancelAlarm').click();document.querySelector('[data-clock-tab=timer]').click();document.getElementById('previewTimerAdd').click();});
  await swipe('#timerHourWheel',160,135,40);assert.equal(Number(await page.$eval('#timerHours',e=>e.value)),alarmFast,'fast swipe matches alarm');assert(alarmFast>alarmSlow, "faster fling advances further");
  // Boundary behavior and three-digit hours.
  await page.focus('#timerHourWheel');let n=Number(await page.$eval('#timerHours',e=>e.value));for(let i=0;i<n;i++)await page.keyboard.press('ArrowDown');await page.keyboard.press('ArrowDown');
  assert.equal(await page.$eval('#timerHours',e=>e.value),'999');assert.deepEqual(await page.$$eval('#timerHourWheel span',es=>es.map(x=>x.textContent)),['998','999','00']);await page.keyboard.press('ArrowUp');assert.equal(await page.$eval('#timerHours',e=>e.value),'0');
  await page.focus('#timerMinuteWheel');await page.keyboard.press('ArrowDown');assert.equal(await page.$eval('#timerMinutes',e=>e.value),'59');await page.keyboard.press('ArrowUp');
  await page.focus('#timerSecondWheel');await page.keyboard.press('ArrowUp');await page.keyboard.press('ArrowUp');
  await page.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'no-preference'}]);await page.keyboard.press('ArrowUp');await page.waitForFunction(()=>!document.getElementById('timerSecondWheel')._frame,{timeout:2000});assert.deepEqual(await page.$$eval('#timerSecondWheel span',es=>es.map(x=>x.textContent)),['02','03','04']);
  await page.click('#previewTimerSave');await page.click('.timer-preset input[role=switch]');
  await page.click('#previewTimerStart');assert.equal(await page.$eval('#previewTimerStart',e=>e.getAttribute('aria-label')),'Jeda timer');await page.click('#previewTimerStart');assert.equal(await page.$eval('#previewTimerStart',e=>e.getAttribute('aria-label')),'Lanjutkan timer');
  await page.evaluate(()=>{document.querySelector('[data-clock-tab=world]').click();document.querySelector('[data-clock-tab=timer]').click();});assert.equal(await page.$eval('.timer-preset input[role=switch]',e=>String(e.checked)),'true');assert.equal(await page.$eval('#previewTimerStart',e=>e.getAttribute('aria-label')),'Lanjutkan timer');
  await page.click('#previewTimerStart');assert.equal(await page.$eval('#previewTimerStart',e=>e.getAttribute('aria-label')),'Jeda timer');await page.click('#previewTimerCancel');await page.click('#previewAlarmDeleteConfirm');assert.equal(await page.$eval('#previewTimerStart',e=>e.getAttribute('aria-label')),'Mulai timer');
 }
 console.log('Chromium: alarm/timer wheel geometry, slow/fast gestures, cancellation, wrap, animation and timer lifecycle');
} finally {await browser.close();}

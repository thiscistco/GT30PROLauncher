// Verify stopwatch controls line up with timer controls and retain shadows and scrolling.
import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const m=process.env.PUPPETEER_MODULE;if(!m||!process.env.CHROME_BIN)throw Error('Set PUPPETEER_MODULE and CHROME_BIN');
const {default:puppeteer}=await import(m.startsWith('/')?pathToFileURL(m).href:m);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-setuid-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 const page=await browser.newPage();
 for(const [width,height] of [[320,560],[320,720],[600,900],[1100,1000]]) for(const theme of ['light','dark']) {
  await page.setViewport({width,height});await page.goto(pathToFileURL(resolve('preview/index.html')).href);await page.evaluate(()=>{localStorage.removeItem('clock_timer_presets');localStorage.removeItem('clock_timer_selected');location.reload()});await page.waitForSelector('#clockLed');await page.evaluate(()=>document.fonts.ready);
  await page.evaluate(theme=>{document.getElementById('clockPage').dataset.theme=theme;document.getElementById('clockLed').click();document.querySelector('[data-clock-tab=timer]').click()},theme);
  const timer=await page.$$eval('#previewTimerActions .clock-control',es=>es.map(e=>{const r=e.getBoundingClientRect();return {w:r.width,h:r.height,top:r.top,left:r.left,right:r.right}}));
  await page.$eval('[data-clock-tab=alarm]',e=>e.click());const add=await page.$eval('#previewAddAlarm',e=>{const r=e.getBoundingClientRect();return {left:r.left,top:r.top,width:r.width,height:r.height}});
  await page.$eval('[data-clock-tab=stopwatch]',e=>e.click());
  const available=await page.evaluate(()=>{const sc=document.querySelector('#previewStopwatchActions .timer-actions-scroll'),s=sc.getBoundingClientRect(),bs=[...sc.querySelectorAll('.clock-control')].map(e=>{let r=e.getBoundingClientRect();return {top:r.top,bottom:r.bottom,left:r.left,right:r.right,w:r.width,h:r.height,shadow:getComputedStyle(e,'::before').boxShadow};});return {s:{left:s.left,top:s.top,right:s.right,bottom:s.bottom},scroll:sc.scrollWidth,client:sc.clientWidth,buttons:bs,hasDisplay:!!document.getElementById('previewStopwatchDisplay')};});
  assert(!available.hasDisplay);assert(available.scroll<=available.client+1,JSON.stringify(available));
  const b=available.buttons;assert.equal(b.length,2);for(const [i,v] of b.entries()){assert(Math.abs(v.w-timer[i].w)<.2 && Math.abs(v.h-timer[i].h)<.2 && Math.abs(v.top-timer[i].top)<.2 && Math.abs(v.left-timer[i].left)<.2);assert(v.top-available.s.top>=4 && available.s.bottom-v.bottom>=4 && v.shadow!=='none');}
  assert(Math.abs((b[0].left+b[1].right)/2-(available.s.left+available.s.right)/2)<.2,JSON.stringify(available));
  assert(b[1].left-b[0].right>4,JSON.stringify(available));const reset=await page.$eval('#previewReset',e=>{let r=e.getBoundingClientRect();return {left:r.left,top:r.top,width:r.width,height:r.height}});for(const k of Object.keys(add))assert(Math.abs(reset[k]-add[k])<.2,JSON.stringify({add,reset}));
  // On unusually narrow viewports, the row can scroll and reveal the last button.
  const narrow=await page.evaluate(()=>{const sc=document.querySelector('#previewStopwatchActions .timer-actions-scroll');sc.style.width='10mm';sc.style.scrollBehavior='auto';sc.scrollLeft=9999;const last=document.getElementById('previewLap').getBoundingClientRect(),r=sc.getBoundingClientRect();return {total:sc.scrollWidth,width:sc.clientWidth,last:last.right,right:r.right};});assert(narrow.total>narrow.width && narrow.last<=narrow.right+.2,JSON.stringify(narrow));
  await page.evaluate(()=>{document.querySelector('[data-clock-tab=timer]').click();document.getElementById('previewTimerAdd').click();if(getComputedStyle(document.getElementById('previewTimerActions')).visibility!=='hidden')throw Error('Timer controls overlay editor');document.querySelector('#timerSecondWheel').dispatchEvent(new KeyboardEvent('keydown',{key:'ArrowUp',bubbles:true}));document.getElementById('previewTimerSave').click();document.querySelector('.timer-preset input[role=switch]').click();document.getElementById('previewTimerStart').click();});
  assert.equal(await page.$eval('#previewTimerStart',e=>e.getAttribute('aria-label')),'Jeda timer');await page.click('#previewTimerCancel');await page.click('#previewAlarmDeleteConfirm');
  await page.$eval('[data-clock-tab=stopwatch]',e=>e.click());await page.click('#previewStopwatchStart');await page.click('#previewLap');assert.equal(await page.$$('#previewLaps .stopwatch-lap').then(a=>a.length),1);await page.click('#previewReset');await page.click('#previewAlarmDeleteConfirm');
 }
 console.log('Chromium: stopwatch controls match timer size, are centered, and retain shadows and scrolling');
} finally {await browser.close();}

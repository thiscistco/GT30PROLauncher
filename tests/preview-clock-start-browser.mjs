// Set PUPPETEER_MODULE and CHROME_BIN to compare visible frame coordinates.
import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
import {resolve} from 'node:path';
const m=process.env.PUPPETEER_MODULE;if(!m||!process.env.CHROME_BIN)throw new Error('Set PUPPETEER_MODULE and CHROME_BIN');
const {default:puppeteer}=await import(m.startsWith('/')?pathToFileURL(m).href:m);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-setuid-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 const page=await browser.newPage();
 for(const [width,height] of [[320,560],[320,720],[600,900],[1100,1000]]) for(const theme of ['light','dark']) {
  await page.setViewport({width,height});await page.goto(pathToFileURL(resolve('preview/index.html')).href);await page.evaluate(()=>document.fonts.ready);
  await page.evaluate(theme=>{document.getElementById('clockPage').dataset.theme=theme;document.getElementById('clockLed').click();},theme);
  const point=sel=>page.$eval(sel,e=>{let r=e.getBoundingClientRect();return {left:r.left,top:r.top,right:r.right,bottom:r.bottom};});
  const city=await point('.world-city-row');
  for(const [tab,id] of [['stopwatch','previewStopwatchDisplay']]) {
   await page.$eval(`[data-clock-tab="${tab}"]`,e=>e.click());const actual=await point('#'+id);
   assert(Math.abs(actual.left-city.left)<.2 && Math.abs(actual.top-city.top)<.2,`${width} ${theme} ${tab} ${JSON.stringify({city,actual})}`);
   const available=await page.evaluate(tab=>{const sc=document.querySelector(`[data-clock-panel="${tab}"] .clock-time-scroll`),s=sc.getBoundingClientRect(),bs=[...sc.querySelectorAll('.clock-control')].map(e=>{let r=e.getBoundingClientRect();return {top:r.top,bottom:r.bottom,right:r.right,w:r.width,h:r.height,shadow:getComputedStyle(e,'::before').boxShadow};});return {s:{top:s.top,right:s.right,bottom:s.bottom},scroll:sc.scrollWidth,client:sc.clientWidth,buttons:bs};},tab);
   assert(available.scroll<=available.client+1,`normal viewport must fit controls: ${JSON.stringify(available)}`);
   for(const b of available.buttons){assert(b.top-available.s.top>=3.5 && available.s.bottom-b.bottom>=4,'shadow vertical clearance');assert(Math.abs(b.w-b.h)<.1);assert(b.shadow!=='none');}
   assert(available.s.right-available.buttons.at(-1).right>=3.5,'last control shadow has right clearance: '+JSON.stringify(available));
  }
  // The stopwatch can grow beyond 99 hours: text must be readable and the
  // horizontal row still exposes its controls when the viewport is narrow.
  await page.evaluate(()=>{const display=document.getElementById('previewStopwatchDisplay');display.textContent='123:45:56.789';display.closest('.clock-time-scroll').scrollLeft=9999;});
  const extended=await page.evaluate(()=>{const display=document.getElementById('previewStopwatchDisplay');display.textContent='123:45:56.789';const sc=display.closest('.clock-time-scroll');sc.style.scrollBehavior='auto';sc.scrollLeft=9999;const end=sc.querySelector('#previewReset').getBoundingClientRect(),outer=sc.getBoundingClientRect();return {content:display.scrollWidth,client:display.clientWidth,total:sc.scrollWidth,width:sc.clientWidth,lastVisible:end.right<=outer.right+.1,end:end.right,outer:outer.right,scrollLeft:sc.scrollLeft};});
  assert(extended.content<=extended.client+1 && extended.total>extended.width && extended.lastVisible,JSON.stringify(extended));
  await page.evaluate(()=>{document.querySelector('[data-clock-tab=timer]').click();document.getElementById('previewTimerAdd').click();document.querySelector('#timerSecondWheel').dispatchEvent(new KeyboardEvent('keydown',{key:'ArrowUp',bubbles:true}));document.getElementById('previewTimerSave').click();document.querySelector('.timer-preset-select').click();document.getElementById('previewTimerStart').click();});
  assert.equal(await page.$eval('#previewTimerStart',e=>e.getAttribute('aria-label')),'Jeda timer');await page.click('#previewTimerCancel');
  await page.$eval('[data-clock-tab=stopwatch]',e=>e.click());await page.click('#previewStopwatchStart');await page.click('#previewLap');assert.equal(await page.$$('#previewLaps .stopwatch-lap').then(a=>a.length),1);await page.click('#previewReset');
 }
 console.log('Chromium: world/stopwatch visible origins align; controls and shadows remain accessible');
} finally {await browser.close();}

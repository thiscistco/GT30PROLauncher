import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
import {resolve} from 'node:path';
const m=process.env.PUPPETEER_MODULE;if(!m||!process.env.CHROME_BIN)throw Error('Set PUPPETEER_MODULE and CHROME_BIN');
const {default:puppeteer}=await import(m.startsWith('/')?pathToFileURL(m).href:m);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-setuid-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 const page=await browser.newPage();let acceptDelete=true;page.on('dialog',d=>acceptDelete?d.accept():d.dismiss());
 for(const [width,height] of [[320,560],[320,720],[600,900],[1100,1000]]) for(const theme of ['light','dark']) {
  await page.setViewport({width,height});await page.goto(pathToFileURL(resolve('preview/index.html')).href);await page.evaluate(()=>{localStorage.removeItem('clock_timer_presets');location.reload()});await page.waitForSelector('#clockLed');
  await page.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await page.evaluate(theme=>{document.getElementById('clockPage').dataset.theme=theme;document.getElementById('clockLed').click();document.querySelector('[data-clock-tab=timer]').click();},theme);
  const geometry=await page.evaluate(()=>{const r=e=>{const x=e.getBoundingClientRect();return {left:x.left,right:x.right,top:x.top,bottom:x.bottom,width:x.width,height:x.height};};return {wheel:r(document.querySelector('.clock-wheel-scroll')),scroll:r(document.querySelector('.timer-actions-scroll')),buttons:['previewTimerStart','previewTimerCancel','previewTimerAdd'].map(id=>{let e=document.getElementById(id);return {...r(e),shadow:getComputedStyle(e,'::before').boxShadow}}),old:!!document.getElementById('previewTimerDisplay')};});
  assert(!geometry.old);let {wheel,scroll,buttons}=geometry;assert(wheel.bottom<=buttons[0].top,JSON.stringify(geometry));assert(Math.abs((buttons[0].left+buttons[2].right)/2-(scroll.left+scroll.right)/2)<.2,JSON.stringify(geometry));
  for(const b of buttons) {assert(Math.abs(b.width-b.height)<.1);assert(b.top-scroll.top>=4 && scroll.bottom-b.bottom>=4);assert.notEqual(b.shadow,'none');}
  assert(buttons[0].right<buttons[1].left && buttons[1].right<buttons[2].left);
  await page.click('#previewTimerAdd');assert.match(await page.$eval('#previewTimerMessage',e=>e.textContent),/valid/);assert.equal(await page.$$('#previewTimerPresets .timer-preset').then(a=>a.length),0);
  await page.focus('#timerMinuteWheel');await page.keyboard.press('ArrowUp');await page.focus('#timerSecondWheel');await page.keyboard.press('ArrowUp');await page.click('#previewTimerAdd');
  assert.equal(await page.$eval('#previewTimerStart',e=>e.getAttribute('aria-label')),'Mulai timer');assert.equal(await page.$eval('.timer-preset-select',e=>e.textContent),'00:01:01');
  await page.click('#previewTimerAdd');assert.equal(await page.$$('#previewTimerPresets .timer-preset').then(a=>a.length),1);
  await page.focus('#timerSecondWheel');await page.keyboard.press('ArrowUp');await page.click('#previewTimerAdd');assert.equal(await page.$$('#previewTimerPresets .timer-preset').then(a=>a.length),2);await page.click('.timer-preset-select');assert.equal(await page.$eval('#timerSeconds',e=>e.value),'1');assert.equal(await page.$eval('#timerMinutes',e=>e.value),'1');
  await page.click('#previewTimerStart');assert.equal(await page.$eval('#previewTimerStart',e=>e.getAttribute('aria-label')),'Jeda timer');await page.click('.timer-preset-select');assert.match(await page.$eval('#previewTimerMessage',e=>e.textContent),/Hentikan/);
  await page.click('#previewTimerStart');assert.equal(await page.$eval('#previewTimerStart',e=>e.getAttribute('aria-label')),'Lanjutkan timer');await page.click('#previewTimerCancel');await page.click('.timer-preset-select');assert.equal(await page.$eval('#timerSeconds',e=>e.value),'1');
  await page.reload();await page.evaluate(()=>{document.getElementById('clockLed').click();document.querySelector('[data-clock-tab=timer]').click()});assert.equal(await page.$eval('.timer-preset-select',e=>e.textContent),'00:01:01');assert.equal(await page.$$('#previewTimerPresets .timer-preset').then(a=>a.length),2);acceptDelete=false;await page.click('.timer-preset .clock-control');assert.equal(await page.$$('#previewTimerPresets .timer-preset').then(a=>a.length),2);acceptDelete=true;await page.click('.timer-preset .clock-control');assert.equal(await page.$eval('.timer-preset-select',e=>e.textContent),'00:01:02');await page.click('.timer-preset .clock-control');assert.equal(await page.$$('#previewTimerPresets .timer-preset').then(a=>a.length),0);await page.reload();await page.evaluate(()=>{document.getElementById('clockLed').click();document.querySelector('[data-clock-tab=timer]').click()});assert.equal(await page.$$('#previewTimerPresets .timer-preset').then(a=>a.length),0);
 }
 console.log('Timer layout and saved presets: centered, add without start, select, block active, persistence, delete');
} finally {await browser.close();}

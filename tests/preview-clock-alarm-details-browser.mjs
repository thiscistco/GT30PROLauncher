// Browser checks for chooser responsiveness, alarm details and long-list scrolling.
import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
import {resolve} from 'node:path';
const m=process.env.PUPPETEER_MODULE;
if(!m || !process.env.CHROME_BIN) throw new Error('Set PUPPETEER_MODULE and CHROME_BIN');
const {default:puppeteer}=await import(m.startsWith('/') ? pathToFileURL(m).href : m);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-setuid-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 const page=await browser.newPage();
 for(const [width,height] of [[320,720],[600,900],[1100,1000]]) for(const theme of ['light','dark']) {
  await page.setViewport({width,height}); await page.goto(pathToFileURL(resolve('preview/index.html')).href); await page.evaluate(()=>document.fonts.ready);
  await page.evaluate(theme=>{document.getElementById('clockPage').dataset.theme=theme;document.getElementById('clockLed').click();document.getElementById('previewCitiesButton').click();},theme);
  const metrics=await page.evaluate(()=>{const scroll=document.querySelector('#previewCities .city-chooser-scroll');scroll.scrollTop=scroll.scrollHeight;const row=[...document.querySelectorAll('.clock-city')].at(-1),r=row.getBoundingClientRect(),time=row.querySelector('.clock-city-time').getBoundingClientRect(),slider=row.querySelector('.alarm-card-switch').getBoundingClientRect();return {scrollW:scroll.scrollWidth,clientW:scroll.clientWidth,scrollH:scroll.scrollHeight,clientH:scroll.clientHeight,scrollTop:scroll.scrollTop,left:r.left,right:r.right,timeLeft:time.left,sliderRight:slider.right};});
  assert(metrics.scrollW<=metrics.clientW,`chooser horizontal overflow ${JSON.stringify(metrics)}`);assert(metrics.scrollH>metrics.clientH && metrics.scrollTop>0,JSON.stringify(metrics));assert(metrics.timeLeft>=metrics.left && metrics.sliderRight<=metrics.right,'time and switch fit');
  // Narrow the chooser and confirm all rows still fit horizontally.
  const narrow=await page.evaluate(()=>{const box=document.getElementById('previewCities');box.style.width='32mm';const scroll=box.querySelector('.city-chooser-scroll'),r=box.querySelector('.clock-city').getBoundingClientRect(),sw=box.querySelector('.alarm-card-switch').getBoundingClientRect();return {scrollW:scroll.scrollWidth,clientW:scroll.clientWidth,left:r.left,right:r.right,sliderLeft:sw.left,sliderRight:sw.right};});
  assert(narrow.scrollW<=narrow.clientW,`narrow chooser horizontal overflow ${JSON.stringify(narrow)}`);assert(narrow.sliderLeft>=narrow.left && narrow.sliderRight<=narrow.right);
  const cityWidth=await page.$eval('.world-city-row',e=>e.getBoundingClientRect().width);
  await page.evaluate(()=>{document.getElementById('previewCitiesClose').click();document.querySelector('[data-clock-tab=alarm]').click();});
  // First: no repeat days. Then edit and select all seven days.
  await page.evaluate(()=>{document.getElementById('previewAddAlarm').click();document.getElementById('previewSaveAlarm').click();document.querySelector('.alarm-card-days').click();});
  assert.equal(await page.$eval('.alarm-card-days',e=>e.textContent),'0 hari');assert.equal(await page.$eval('#previewAlarmInfoDays',e=>e.textContent),'Pengulangan: Tidak berulang');await page.keyboard.press('Escape');assert(await page.$eval('#previewAlarmInfoOverlay',e=>e.hidden));
  await page.evaluate(()=>{document.querySelector('.alarm-card-time').click();document.querySelectorAll('#previewAlarmDays input').forEach(e=>{if(!e.checked)e.click()});document.getElementById('previewSaveAlarm').click();document.querySelector('.alarm-card-days').click();});
  assert.equal(await page.$eval('.alarm-card-days',e=>e.textContent),'7 hari');assert.equal(await page.$eval('#previewAlarmInfoDays',e=>e.textContent),'Pengulangan: Senin, Selasa, Rabu, Kamis, Jumat, Sabtu, Minggu');await page.click('#previewAlarmInfoClose');
  // Add enough alarms to overflow, then scroll down and remove the last one.
  await page.evaluate(()=>{for(let i=0;i<9;i++){document.getElementById('previewAddAlarm').click();document.getElementById('previewSaveAlarm').click();}});
  const scrolling=await page.evaluate(()=>{const panel=document.getElementById('clockPanelScroll'),chooser=document.querySelector('#previewCities .city-chooser-scroll');const a=getComputedStyle(panel,'::-webkit-scrollbar-thumb'),b=getComputedStyle(chooser,'::-webkit-scrollbar-thumb'),at=getComputedStyle(panel,'::-webkit-scrollbar-track'),bt=getComputedStyle(chooser,'::-webkit-scrollbar-track');panel.scrollTop=panel.scrollHeight;return {cardWidth:document.querySelector('.alarm-card').getBoundingClientRect().width,count:document.querySelectorAll('.alarm-card').length,scrollTop:panel.scrollTop,overflow:panel.scrollHeight>panel.clientHeight,thumb:a.backgroundColor,otherThumb:b.backgroundColor,track:at.backgroundColor,otherTrack:bt.backgroundColor};});
  assert(Math.abs(scrolling.cardWidth-cityWidth)<.1,`long-list card width ${scrolling.cardWidth} vs city ${cityWidth}`);assert.equal(scrolling.count,10);assert(scrolling.overflow && scrolling.scrollTop>0,JSON.stringify(scrolling));assert.equal(scrolling.thumb,scrolling.otherThumb);assert.equal(scrolling.track,scrolling.otherTrack);
  await page.evaluate(()=>[...document.querySelectorAll('.alarm-delete')].at(-1).click());assert.equal(await page.$$('.alarm-card').then(a=>a.length),10);await page.click('#previewAlarmDeleteConfirm');assert.equal(await page.$$('.alarm-card').then(a=>a.length),9);
 }
 console.log('Chromium: no sideways city scroll; alarm details, delete size and long-list scrolling in light/dark themes');
} finally {await browser.close();}

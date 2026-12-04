import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
import {resolve} from 'node:path';
const m=process.env.PUPPETEER_MODULE;
if(!m || !process.env.CHROME_BIN) throw new Error('Set PUPPETEER_MODULE and CHROME_BIN');
const {default:puppeteer}=await import(m.startsWith('/') ? pathToFileURL(m).href : m);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-setuid-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 const page=await browser.newPage();
 for(const [width,height] of [[320,560],[320,720],[600,900],[1100,1000]]) for(const theme of ['light','dark']) {
  await page.setViewport({width,height});await page.goto(pathToFileURL(resolve('preview/index.html')).href);await page.click('#deviceZoomIn');await page.click('#deviceZoomIn');await page.evaluate(()=>document.fonts.ready);
  await page.evaluate(theme=>{document.getElementById('clockPage').dataset.theme=theme;document.getElementById('clockLed').click();document.querySelector('[data-clock-tab=alarm]').click();document.getElementById('previewAddAlarm').click();},theme);
  const measure=(atEnd=true)=>page.evaluate(atEnd=>{const q=s=>document.querySelector(s), r=s=>q(s).getBoundingClientRect(), scroll=q('.alarm-editor-scroll');scroll.scrollTop=atEnd ? scroll.scrollHeight : 0;let day=r('#previewAlarmDays label span'), cancel=r('#previewCancelAlarm'),save=r('#previewSaveAlarm'),action=r('.alarm-editor-actions'),content=r('.alarm-editor-content'),viewport=r('.alarm-editor-scroll'),frame=r('#previewAlarmForm');return {gap:cancel.top-day.bottom,gapSave:save.top-day.bottom,bottom:frame.bottom-save.bottom,viewportBottom:viewport.bottom-save.bottom,contentBottom:content.bottom-save.bottom,shadowSpace:action.bottom-save.bottom,shadow:getComputedStyle(q('#previewSaveAlarm'),'::before').boxShadow,dayWidth:day.width,dayHeight:day.height,cancelW:cancel.width,cancelH:cancel.height};},atEnd);
  const initial=await measure(false);if(initial.viewportBottom>=4) assert(initial.shadow.includes('rgb'),'initial bottom shadow preserved');
  const g=await measure();assert(g.gap>8,'day/action gap must not touch: '+JSON.stringify(g));assert(Math.abs(g.gap-g.gapSave)<.2);assert(g.bottom>8 && g.viewportBottom>4,'bottom frame and shadow clearance: '+JSON.stringify(g));assert(g.shadowSpace>=4 && g.contentBottom>=4 && g.shadow.includes('rgb'),'bottom shadow is not clipped');assert(Math.abs(g.dayWidth-g.dayHeight)<.1 && Math.abs(g.cancelW-g.cancelH)<.1);
  await page.click('#previewAlarmDays input[value="1"] + span');await page.click('#previewSaveAlarm');assert.equal(await page.$$('.alarm-card').then(a=>a.length),1,'save remains accessible');await page.click('.alarm-card-time');assert(await page.$eval('#previewAlarmDays input[value="1"]',e=>e.checked));
  // A very narrow editor still keeps all seven days on one line, leaves the
  // controls scrollable and reveals each focused action without clipping.
  await page.$eval('#previewAlarmForm',e=>{e.style.width='30mm'});const narrow=await measure();
  assert(narrow.gap>8 && narrow.shadowSpace>=4 && narrow.viewportBottom>4,JSON.stringify(narrow));
  const row=await page.$$eval('#previewAlarmDays label',es=>es.map(e=>e.getBoundingClientRect().top));assert(row.every(y=>Math.abs(y-row[0])<.1));
  const visible=await page.evaluate(()=>{const e=document.getElementById('previewEditorDelete');e.focus();const r=e.getBoundingClientRect(),s=e.parentElement.getBoundingClientRect();return {left:r.left,right:r.right,parentLeft:s.left,parentRight:s.right, scroll:e.parentElement.scrollLeft, width:e.parentElement.clientWidth, total:e.parentElement.scrollWidth};});assert(visible.left>=visible.parentLeft-.1 && visible.right<=visible.parentRight+.1,'focus reveals delete in narrow action row: '+JSON.stringify(visible));
  await page.evaluate(()=>document.getElementById('previewAlarmClose').click());assert.equal(await page.$$('.alarm-card').then(a=>a.length),1);
 }
 console.log('Chromium: reduced alarm gap, unobstructed bottom shadows, responsive days and accessible editor actions');
} finally {await browser.close();}

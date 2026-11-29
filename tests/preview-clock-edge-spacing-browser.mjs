import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
import {resolve} from 'node:path';
const m=process.env.PUPPETEER_MODULE;if(!m||!process.env.CHROME_BIN) throw Error('Set PUPPETEER_MODULE and CHROME_BIN');
const {default:puppeteer}=await import(m.startsWith('/')?pathToFileURL(m).href:m);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-setuid-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 const page=await browser.newPage();
 for(const [w,h] of [[320,560],[320,720],[600,900],[1100,1000]]) for(const theme of ['light','dark']) {
  await page.setViewport({width:w,height:h});await page.goto(pathToFileURL(resolve('preview/index.html')).href);await page.evaluate(()=>document.fonts.ready);
  await page.evaluate(theme=>{document.getElementById('clockPage').dataset.theme=theme;document.getElementById('clockLed').click()},theme);
  const cityTop=await page.$eval('#previewWorld .world-city-row',e=>e.getBoundingClientRect().top);
  await page.evaluate(()=>document.querySelector('[data-clock-tab=timer]').click());
  for(const id of ['previewTimerStart','previewTimerCancel']) {const top=await page.$eval('#'+id,e=>e.getBoundingClientRect().top);assert(Math.abs(cityTop-top)<.2,`timer and city top ${w} ${h} ${theme}: ${cityTop} ${top}`)}
  for(const [tab,add,form,close,last] of [['alarm','previewAddAlarm','previewAlarmForm','previewAlarmClose','previewSaveAlarm'],['timer','previewTimerAdd','previewTimerForm','previewTimerClose','previewTimerSave']]) {
   await page.evaluate(([tab,add])=>{document.querySelector(`[data-clock-tab=${tab}]`).click();document.getElementById(add).click()},[tab,add]);
   const measure=()=>page.evaluate(([form,close,last])=>{const box=document.getElementById(form),sc=box.querySelector('.alarm-editor-scroll');sc.scrollTop=sc.scrollHeight;let r=e=>e.getBoundingClientRect(),a=r(box),b=r(document.getElementById(close)),c=r(document.getElementById(last)),v=r(sc);return {top:b.top-a.top,bottom:a.bottom-c.bottom,shadow:v.bottom-c.bottom,scroll:sc.scrollHeight-sc.clientHeight};},[form,close,last]);
   if(tab==='timer') { await page.evaluate(()=>document.getElementById('previewTimerSave').click()); assert.match(await page.$eval('#previewTimerEditorMessage',e=>e.textContent),/./,'invalid duration message remains visible'); }
   let g=await measure();assert(Math.abs(g.top-g.bottom)<.3 && g.shadow>=4,`${tab} ${w} ${h} ${theme}: ${JSON.stringify(g)}`);
   // The bottom actions remain reachable and balanced after scrolling on small frames.
   await page.$eval('#'+form,e=>e.style.height='36mm');g=await measure();assert(g.scroll>0 && Math.abs(g.top-g.bottom)<1.1 && g.shadow>=4,`${tab} scrolled ${JSON.stringify(g)}`);
   await page.evaluate(()=>document.getElementById('clockBack').click());assert(await page.$eval('#clockPage',e=>e.hidden),'header closes with editor open');
   await page.evaluate(()=>document.getElementById('clockLed').click());assert(await page.$eval('#'+form,e=>e.hidden),'reopening resets editor');
  }
  for(const tab of ['world','alarm','timer','stopwatch']) {await page.evaluate(tab=>{document.querySelector(`[data-clock-tab=${tab}]`).click();document.getElementById('clockBack').click()},tab);assert(await page.$eval('#clockPage',e=>e.hidden),`${tab} header closes clock`);await page.evaluate(()=>document.getElementById('clockLed').click());}
 }
 console.log('Clock timer, settings edge gaps, scrolling and direct header exit OK');
} finally {await browser.close()}

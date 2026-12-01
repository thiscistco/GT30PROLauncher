import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
import {resolve} from 'node:path';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
const modules=[['#openClockModule','#clockPage','#clockBack'],['#openCalendarModule','#calendarPage','#calendarBack'],['#openNotesModule','#notesPage','#notesBack'],['#openTimetableModule','#timetablePage','#timetableBack'],['#superWeather','#weatherPage','#weatherBack']];
try {
 for (const width of [320,390,768]) {
  const page=await browser.newPage(); await page.setViewport({width,height:950});
  await page.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await page.goto(pathToFileURL(resolve('preview/index.html')).href,{waitUntil:'load'}); await page.click('#tabSuper');
  const sizes={};
  for(const theme of ['light','dark']) {
   await page.click('#dockDeviceSettings'); await page.click(theme==='light'?'#settingsThemeLight':'#settingsThemeDark');
   assert.equal(await page.$eval('#previewSettings',e=>e.hidden),false);
   for(const id of ['superPage','drawerPage','clockPage','calendarPage','notesPage','timetablePage','weatherPage'])
    assert.equal(await page.$eval('#'+id,e=>e.dataset.theme),theme,id);
   await page.click('#superBack');
   const expected=theme==='light'?'rgb(229, 229, 229)':'rgb(41, 45, 50)';
   assert.equal(await page.$eval('#superPage',e=>getComputedStyle(e).backgroundColor),expected);
   for (const [open,section,back] of modules) {
    await page.click(open);
    const result=await page.evaluate((section,back)=>{const p=document.querySelector(section),b=document.querySelector(back),c=getComputedStyle(p),s=getComputedStyle(b),r=b.getBoundingClientRect(); return {hidden:p.hidden,bg:c.backgroundColor,shadow:s.boxShadow,w:r.width,h:r.height};},section,back);
    assert.equal(result.hidden,false,section); assert.equal(result.bg,expected,section); assert.notEqual(result.shadow,'none',back);
    if(theme==='light') sizes[section]=[result.w,result.h]; else assert.deepEqual([result.w,result.h],sizes[section],section+' geometry');
    if(section==='#calendarPage') {
     await page.waitForFunction(()=>{const e=document.querySelector('#calendarPage .calendar-day.selected'); return e && getComputedStyle(e,'::before').boxShadow.includes('inset')});
    }
    if(section==='#clockPage') {
     const clock=await page.$eval('#clockPage .clock-hud',e=>getComputedStyle(e).boxShadow);assert.match(clock,/inset/);
    }
    await page.click(back);
   }
   await page.click('#dockDrawer'); assert.equal(await page.$eval('#drawerPage',e=>getComputedStyle(e).backgroundColor),expected);
   await page.click('#dockSuper');
  }
  await page.close();
 }
 console.log('All owned modules and drawer follow shared light/dark palette, surfaces, theme selection and geometry');
} finally { await browser.close(); }

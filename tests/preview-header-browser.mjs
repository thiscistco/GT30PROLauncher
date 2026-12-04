// Real browser layout regression. Run with a local puppeteer-core installation:
// PUPPETEER_MODULE=/path/to/puppeteer-core.js CHROME_BIN=/path/to/chromium node tests/preview-header-browser.mjs
import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
import {resolve} from 'node:path';
const moduleName=process.env.PUPPETEER_MODULE;
if(!moduleName || !process.env.CHROME_BIN) throw new Error('Set PUPPETEER_MODULE and CHROME_BIN to run this browser regression');
const {default:puppeteer}=await import(moduleName.startsWith('/') ? pathToFileURL(moduleName).href : moduleName);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-setuid-sandbox','--disable-dev-shm-usage'],headless:true});
try {
  const page=await browser.newPage();
  for(const [width,height] of [[320,720],[600,900],[1100,1000]]) {
    await page.setViewport({width,height,deviceScaleFactor:1});
    await page.goto(pathToFileURL(resolve('preview/index.html')).href,{waitUntil:'load'});
    await page.evaluate(()=>document.fonts.ready);
    const positions=await page.evaluate(()=>{
      const names=['super','clock','calendar','weather','timetable','notes','drawer'];
      const screen=document.querySelector('.screen').getBoundingClientRect();
      return names.map(name=>{
        const page=document.getElementById(name+'Page');page.hidden=false;
        const back=document.getElementById(name+'Back').getBoundingClientRect();
        const title=page.querySelector('.app-title:not([hidden]), .calendar-heading');
        const tr=title && title.getBoundingClientRect();
        const out={name,left:back.left-screen.left,top:back.top-screen.top,width:back.width,height:back.height,
          titleLeft:tr && tr.left-screen.left,titleCenter:tr && tr.top+tr.height/2-screen.top,font:title && getComputedStyle(title).fontSize};
        page.hidden=true;return out;
      });
    });
    const reference=positions[0];
    for(const p of positions) for(const key of ['left','top','width','height']) assert(Math.abs(p[key]-reference[key])<.05,`${width}px ${p.name} ${key}: ${p[key]} != ${reference[key]}`);
    const titles=positions.slice(1).filter(p=>p.name!=='drawer'), first=titles[0];
    for(const p of titles) {
      assert(Math.abs(p.titleLeft-first.titleLeft)<.05,`${width}px ${p.name} title left`);
      assert(Math.abs(p.titleCenter-first.titleCenter)<.05,`${width}px ${p.name} title center`);
      assert.equal(p.font,first.font,`${width}px ${p.name} font size`);
    }
    const setting=await page.evaluate(()=>{
      document.getElementById('superPage').hidden=false;
      document.getElementById('dockDeviceSettings').click();
      const back=document.getElementById('superBack').getBoundingClientRect();
      const label=document.getElementById('settingsTitle'), r=label.getBoundingClientRect();
      const screen=document.querySelector('.screen').getBoundingClientRect();
      return {hidden:label.hidden,top:back.top-screen.top,left:back.left-screen.left,titleLeft:r.left-screen.left,titleCenter:r.top+r.height/2-screen.top};
    });
    assert(!setting.hidden); for(const key of ['top','left']) assert(Math.abs(setting[key]-reference[key])<.05,`${width}px settings ${key}`);
    for(const key of ['titleLeft','titleCenter']) assert(Math.abs(setting[key]-first[key])<.05,`${width}px settings ${key}`);
  }
  console.log('Chromium header layout: matching back arrows and titles across seven pages and Settings at three viewport sizes');
} finally { await browser.close(); }

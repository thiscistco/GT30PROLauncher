import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox'],headless:true});
try {
 for(const width of [320,380,1000]) for(const dark of [false,true]) {
  const p=await browser.newPage();await p.setViewport({width,height:950});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await p.goto(pathToFileURL(resolve('preview/index.html')).href);await p.click('#tabSuper');
  if(dark) await p.evaluate(()=>document.querySelectorAll('[data-theme]').forEach(e=>e.dataset.theme='dark'));
  async function compare(back,icons) {
   const data=await p.evaluate((back,icons)=>{let rect=s=>document.querySelector(s).getBoundingClientRect().toJSON();return {ref:rect(back+' span'),targets:icons.map(s=>({button:rect(s),icon:rect(s+' span')}))}},back,icons);
   for(const {button,icon} of data.targets){assert(Math.abs(icon.width-data.ref.width)<.15 && Math.abs(icon.height-data.ref.height)<.15,JSON.stringify({back,button,icon,ref:data.ref}));assert(Math.abs((icon.left+icon.right-button.left-button.right)/2)<.15);assert(Math.abs((icon.top+icon.bottom-button.top-button.bottom)/2)<.15);}
  }
  await compare('#superBack',['#superStar','#superSort']);await p.click('#superSort');await compare('#superBack',['#superStar','#superSort']);
  await p.click('#dockDrawer');await compare('#drawerBack',['#drawerIcon','#drawerFavorite','#drawerSort']);await p.click('#drawerSort');await compare('#drawerBack',['#drawerSort']);await p.click('#dockSuper');
  await p.$eval('#openClockModule',e=>e.click());await compare('#clockBack',['#previewCitiesButton']);await p.$eval('[data-clock-tab="alarm"]',e=>e.click());await compare('#clockBack',['#previewAddAlarm']);await p.$eval('[data-clock-tab="timer"]',e=>e.click());await compare('#clockBack',['#previewTimerAdd']);await p.$eval('#clockBack',e=>e.click());
  await p.$eval('#openCalendarModule',e=>e.click());await compare('#calendarBack',['#calendarInfoOpen']);await p.close();
 }
 console.log('Header glyph sizing and centering match back arrow across pages, modes, widths and themes');
}finally {await browser.close();}

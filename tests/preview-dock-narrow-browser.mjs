import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for(const width of [320,360,405])for(const theme of ['light','dark'])for(const mode of ['super','drawer']) {
  const p=await browser.newPage();await p.setViewport({width,height:480});await p.goto((process.env.PREVIEW_URL||'http://127.0.0.1:4173/')+`super-app.html#${theme}-${mode}-idle`,{waitUntil:'load'});
  const g=await p.evaluate(()=>{let r=s=>document.querySelector(s).getBoundingClientRect().toJSON();let visible=[...document.querySelectorAll('.page-switch-item')].filter(e=>e.getClientRects().length);return {search:r('.search-field'),nav:r('.page-switch'),settings:r('.dock-settings'),input:r('#superSearchInput'),links:visible.map(e=>({label:e.getAttribute('aria-label'),rect:e.getBoundingClientRect().toJSON()}))};});
  for(const r of [g.search,g.nav,g.settings,g.input,...g.links.map(x=>x.rect)])assert(r.left>=0 && r.right<=width && r.top>=0 && r.bottom<=480,JSON.stringify({width,theme,mode,g}));
  assert(g.nav.right<g.settings.left);assert(g.search.height>g.input.height-.05);
  // Native voice button is 76dp with a width-dependent right margin; assume 1 CSS px = 1 dp.
  const voiceLeft=width-16-Math.round(width/70.9*25.4/96*10)-76;
  assert(g.settings.right<voiceLeft,JSON.stringify({width,settings:g.settings.right,voiceLeft}));
  await p.close();
 }
 console.log('15mm dock and search fit 320–405px content; estimated native voice avoids settings');
}finally{await browser.close();}

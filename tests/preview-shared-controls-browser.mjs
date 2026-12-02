import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for(const theme of ['light','dark'])for(const zoom of [50,100]) {
  const p=await browser.newPage();await p.setViewport({width:1280,height:1000});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await p.goto((process.env.PREVIEW_URL||'http://127.0.0.1:4173/'),{waitUntil:'load'});if(zoom===100)await p.click('#deviceZoomReset');await p.click('#tabSuper');await p.$eval('#appVoiceFab',e=>e.scrollIntoView({block:'center'}));
  await p.evaluate(t=>{document.querySelector('#superPage').dataset.theme=t;document.querySelector('#drawerPage').dataset.theme=t;},theme);
  const f=await(await p.$('#superSharedFrame')).contentFrame();await f.waitForFunction(t=>location.hash.startsWith('#'+t+'-'),{},theme);
  async function point(selector,fx=.5,fy=.5){await p.$eval('#appVoiceFab',e=>e.scrollIntoView({block:'center'}));let fr=await p.$eval('#superSharedFrame',e=>{let r=e.getBoundingClientRect();return {x:r.left,y:r.top,k:r.width/e.offsetWidth}});let q=await f.$eval(selector,(e,x,y)=>{let r=e.getBoundingClientRect();return {x:r.left+r.width*x,y:r.top+r.height*y}},fx,fy);return {x:fr.x+q.x*fr.k,y:fr.y+q.y*fr.k,k:fr.k};}
  async function swipeSwitch(from,to){let a=await point('.page-switch',from),b=await point('.page-switch',to);await p.mouse.move(a.x,a.y);await p.mouse.down();await p.mouse.move(b.x,b.y,{steps:7});await p.mouse.up();}
  await swipeSwitch(.75,.25);assert(await p.$eval('#drawerPage',e=>e.hidden),'wrong-way drag must not become a click');await swipeSwitch(.25,.75);await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);await swipeSwitch(.25,.75);assert(!(await p.$eval('#drawerPage',e=>e.hidden)),'wrong-way drawer drag must not become a click');await swipeSwitch(.75,.25);await p.waitForFunction(()=>!document.querySelector('#superPage').hidden && document.querySelector('#drawerPage').hidden);
  let search=await f.$('#superSearchInput');await f.evaluate(()=>{document.querySelector('#superSearchInput').value='tetap';});
  let setting=await point('#openSettings');await p.mouse.click(setting.x,setting.y);assert.match(await p.$eval('#systemPanelTitle',e=>e.textContent),/Setelan launcher/);assert(!(await p.$eval('#previewSettings',e=>e.hidden)));assert.equal(await p.$eval('#systemPanelPreview',e=>getComputedStyle(e).backgroundColor),theme==='dark'?'rgb(41, 45, 50)':'rgb(229, 229, 229)');
  assert(await p.$eval('#settingsGlow',e=>e.getClientRects().length>0));assert(await p.$eval('#settingsThemeDark',e=>e.getClientRects().length>0));await p.click('#systemPanelBack');assert(!(await p.$eval('#superPage',e=>e.hidden)));assert.equal(await f.$eval('#superSearchInput',e=>e.value),'tetap');assert(await f.evaluate(el=>el===document.querySelector('#superSearchInput'),search));
  await swipeSwitch(.25,.75);await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);setting=await point('#openSettings');await p.mouse.click(setting.x,setting.y);assert.match(await p.$eval('#systemPanelTitle',e=>e.textContent),/Pengaturan perangkat/);assert(await p.$eval('#previewSettings',e=>e.hidden));assert.equal(await p.$eval('#systemPanelPreview',e=>getComputedStyle(e).backgroundColor),theme==='dark'?'rgb(41, 45, 50)':'rgb(229, 229, 229)');await p.click('#systemPanelBack');assert(!(await p.$eval('#drawerPage',e=>e.hidden)));
  await p.close();
 }
 console.log('Switch drags, persistent search and context-specific themed settings at 50%/100%');
}finally{await browser.close();}

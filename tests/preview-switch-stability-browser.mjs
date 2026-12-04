import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for(const width of [320,768,1280]) for(const theme of ['light','dark']) {
  const p=await browser.newPage();await p.setViewport({width,height:1000});const errors=[];p.on('pageerror',e=>errors.push(e.message));
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});await p.click('#tabSuper');
  await p.evaluate(t=>{document.querySelector('#superPage').dataset.theme=t;document.querySelector('#drawerPage').dataset.theme=t;},theme);
  const f=await(await p.$('#superSharedFrame')).contentFrame();await f.waitForFunction(t=>location.hash.startsWith('#'+t+'-'),{},theme);
  await f.evaluate(()=>{window.savedInput=document.querySelector('#superSearchInput');window.savedField=document.querySelector('.search-field');window.savedDocument=document;});
  const initial=await f.evaluate(()=>{const e=document.querySelector('.search-field'),r=e.getBoundingClientRect(),nav=document.querySelector('.page-switch').getBoundingClientRect(),icon=document.querySelector('.dock-icon').getBoundingClientRect(),settings=document.querySelector('.dock-settings').getBoundingClientRect();return {rect:[r.x,r.y,r.width,r.height],shadow:getComputedStyle(e).boxShadow,background:getComputedStyle(e).backgroundColor,nav:[nav.width,nav.left,nav.right],icon:icon.width,settings:[settings.left,settings.right]};});
  assert(Math.abs(initial.nav[0]-30*96/25.4)<.05);assert(Math.abs(initial.icon-6.3*96/25.4)<.05);assert(initial.settings[0]>=initial.nav[2]);assert(initial.nav[0]<224);
  async function click(target){let frame=await p.$eval('#superSharedFrame',e=>{let r=e.getBoundingClientRect();return {x:r.left,y:r.top,w:r.width}}),x=await f.$eval(target,e=>{let r=e.getBoundingClientRect();return {x:r.left+r.width/2,y:r.top+r.height/2,w:innerWidth}});await p.mouse.click(frame.x+x.x*frame.w/x.w,frame.y+x.y*frame.w/x.w);}
  await click('#openAppDrawer');await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);
  const after=await f.evaluate(()=>{const e=document.querySelector('.search-field'),r=e.getBoundingClientRect();return {same:window.savedDocument===document&&window.savedInput===document.querySelector('#superSearchInput')&&window.savedField===e,rect:[r.x,r.y,r.width,r.height],shadow:getComputedStyle(e).boxShadow,background:getComputedStyle(e).backgroundColor};});
  assert(after.same,'search DOM remains mounted');assert.deepEqual(after.rect,initial.rect);assert.equal(after.shadow,initial.shadow);assert.equal(after.background,initial.background);
  assert.notEqual(await p.$eval('#appVoiceFab',e=>getComputedStyle(e).display),'none');
  await p.click('#appVoiceFab');await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);assert(!(await p.$eval('#voiceReview',e=>e.hidden)));await p.waitForFunction(()=>document.querySelector('#voiceReview').getAnimations().length===0);await p.click('#voiceCancel');await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);
  await click('#openSettings');assert(!(await p.$eval('#systemPanelPreview',e=>e.hidden)));assert.match(await p.$eval('#systemPanelTitle',e=>e.textContent),/Pengaturan perangkat/);await p.click('#systemPanelBack');assert(!(await p.$eval('#drawerPage',e=>e.hidden)));
  await click('#openSuperApp');await p.waitForFunction(()=>!document.querySelector('#superPage').hidden);assert(await f.evaluate(()=>window.savedInput===document.querySelector('#superSearchInput')));
  assert.deepEqual(errors,[]);await p.close();
 }
 console.log('Compact switch, persistent search, voice preview and settings navigation OK');
} finally {await browser.close();}

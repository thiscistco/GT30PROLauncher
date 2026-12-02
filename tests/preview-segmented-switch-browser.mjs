import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
const root=process.env.PREVIEW_URL || 'http://127.0.0.1:4173/';
try {
 for(const width of [320,768,1280]) for(const theme of ['light','dark']) {
  const p=await browser.newPage();await p.setViewport({width,height:900});await p.emulateMediaFeatures([{name:'prefers-color-scheme',value:'dark'}]);
  const errors=[];p.on('pageerror',e=>errors.push(e.message));
  await p.goto(root,{waitUntil:'load'});await p.evaluate(()=>localStorage.removeItem('gt30-calendar-theme'));await p.reload({waitUntil:'load'});
  assert.equal(await p.$eval('#superPage',e=>e.dataset.theme),'light','fresh preview defaults to light even when OS is dark');
  await p.click('#tabSuper');
  if(theme==='dark') await p.evaluate(()=>{document.querySelector('#superPage').dataset.theme='dark';document.querySelector('#drawerPage').dataset.theme='dark';});
  async function frame(id){return (await p.$(id)).contentFrame();}
  async function clickLink(outer,selector) {
   const f=await frame(outer),fr=await p.$eval(outer,e=>{let r=e.getBoundingClientRect();return {x:r.left,y:r.top,w:r.width};});
   const target=await f.$eval(selector,e=>{let r=e.getBoundingClientRect();return {x:r.left+r.width/2,y:r.top+r.height/2,w:innerWidth};});
   await p.mouse.click(fr.x+target.x*fr.w/target.w,fr.y+target.y*fr.w/target.w);
  }
  async function inspect(outer,active) {
   const f=await frame(outer);await f.waitForFunction(t=>location.hash.startsWith(t==='dark'?'#dark-':'#light-'),{},theme);
   const state=await f.evaluate(()=>{let main=document.querySelector('main'),nav=document.querySelector('.page-switch'),r=nav.getBoundingClientRect();return {active:[...nav.querySelectorAll('[aria-current]')].find(e=>e.getClientRects().length).getAttribute('aria-label'),visible:[...main.children].filter(e=>getComputedStyle(e).display!=='none').map(e=>e.tagName),bounds:[r.left,r.top,r.right,r.bottom,innerWidth,innerHeight],color:getComputedStyle(main).backgroundColor};});
   assert.equal(state.active,active);assert.deepEqual(state.visible,['HEADER','NAV','A']);assert.equal(state.color,theme==='light'?'rgb(229, 229, 229)':'rgb(41, 45, 50)');
   let [l,t,r,b,w,h]=state.bounds;assert(l>=0&&t>=0&&r<=w&&b<=h);
   assert.equal(await p.$eval('#superDock',e=>getComputedStyle(e).display),'none');assert.notEqual(await p.$eval('#appVoiceFab',e=>getComputedStyle(e).display),'none');
  }
  await inspect('#superSharedFrame','Super App');
  await clickLink('#superSharedFrame','#openAppDrawer');await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);
  await inspect('#superSharedFrame','App Drawer');
  await clickLink('#superSharedFrame','#openSuperApp');await p.waitForFunction(()=>!document.querySelector('#superPage').hidden&&document.querySelector('#drawerPage').hidden);
  await inspect('#superSharedFrame','Super App');
  await clickLink('#superSharedFrame','#openAppDrawer');await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);
  await p.keyboard.press('Escape');await p.waitForFunction(()=>!document.querySelector('#superPage').hidden);
  await p.keyboard.press('Escape');await p.waitForFunction(()=>document.querySelector('#superPage').hidden);
  assert.deepEqual(errors,[]);await p.close();
 }
 // Explicit saved choices continue to override the default.
 const p=await browser.newPage();await p.emulateMediaFeatures([{name:'prefers-color-scheme',value:'dark'}]);await p.goto(root);await p.evaluate(()=>localStorage.setItem('gt30-calendar-theme','dark'));await p.reload();assert.equal(await p.$eval('#superPage',e=>e.dataset.theme),'dark');
 await p.evaluate(()=>localStorage.setItem('gt30-calendar-theme','system'));await p.reload();assert.equal(await p.$eval('#superPage',e=>e.dataset.theme),'dark');await p.evaluate(()=>localStorage.removeItem('gt30-calendar-theme'));await p.close();
 console.log('Search and icon switch surfaces: light default, saved themes, dark mode, navigation, back and responsive bounds OK');
} finally {await browser.close();}

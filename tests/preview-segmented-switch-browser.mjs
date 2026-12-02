import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for(const width of [320,768,1280]) for(const theme of ['light','dark']) {
  const p=await browser.newPage();await p.setViewport({width,height:900});
  const errors=[];p.on('pageerror',e=>errors.push(e.message));
  await p.goto(process.env.PREVIEW_URL || 'http://127.0.0.1:4173/',{waitUntil:'load'});
  await p.click('#tabSuper');await p.$eval('#superPage',(e,t)=>e.dataset.theme=t,theme);
  let frame=await (await p.$('#superSharedFrame')).contentFrame();
  await frame.waitForFunction(t=>location.hash===(t==='dark'?'#dark':''),{},theme);
  assert.equal(await frame.$eval('.page-switch [aria-current]',e=>e.textContent),'Super App');
  const geom=await frame.$eval('.page-switch',e=>{let r=e.getBoundingClientRect();return [r.left,r.top,r.right,r.bottom,innerWidth,innerHeight];});
  assert(geom[0]>=0 && geom[1]>=0 && geom[2]<=geom[4] && geom[3]<=geom[5]);
  const clickDrawer=async()=>{const fr=await p.$eval('#superSharedFrame',e=>{const r=e.getBoundingClientRect();return {x:r.left,y:r.top,width:r.width};});const target=await frame.$eval('#openAppDrawer',e=>{const r=e.getBoundingClientRect();return {x:r.left+r.width/2,y:r.top+r.height/2,width:innerWidth};});await p.mouse.click(fr.x+target.x*fr.width/target.width,fr.y+target.y*fr.width/target.width);};
  await clickDrawer();await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);
  assert.equal(await p.$eval('#dockDrawer',e=>e.getAttribute('aria-pressed')),'true');
  assert.equal(await p.$eval('#dockSuper',e=>e.getAttribute('aria-pressed')),'false');
  await p.click('#dockSuper');await p.waitForFunction(()=>!document.querySelector('#superPage').hidden && document.querySelector('#drawerPage').hidden);
  frame=await (await p.$('#superSharedFrame')).contentFrame();await clickDrawer();
  await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);
  await p.keyboard.press('Escape');await p.waitForFunction(()=>!document.querySelector('#superPage').hidden);
  assert.deepEqual(errors,[]);await p.close();
 }
 console.log('Two-way page switch: themes, zoom, bounds, navigation, selection and back OK');
} finally {await browser.close();}

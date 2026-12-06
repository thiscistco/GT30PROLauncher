import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {pathToFileURL} from 'node:url';
const source=readFileSync('app/src/main/java/com/gt30pro/launcher/SharedThemeTokens.java','utf8');
const value=name=>{let m=source.match(new RegExp('\\b'+name+'=0x([0-9A-F]{8})'));assert(m,name);return parseInt(m[1],16)>>>0};
const rgba=s=>{let n=s.match(/[\d.]+/g).map(Number);return (((Math.round((n[3]??1)*255)<<24) | n[0]<<16 | n[1]<<8 | n[2])>>>0)};
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 // The shared App Drawer fixture plates render the same gear-based raised
 // shadow as the Android app icon plates; their pressed state uses the inset pair.
 const page=await browser.newPage();await page.setViewport({width:1000,height:1000});
 await page.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});
 await page.click('#tabSuper');
 const frame=await (await page.$('#superSharedFrame')).contentFrame();
 await frame.waitForSelector('.drawer-preview-area');
 await frame.$eval('#openAppDrawer',e=>e.click());
 await page.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);
 for(const [theme,prefix] of [['light','LIGHT'],['dark','DARK']]) {
  await page.evaluate(theme=>{const f=document.getElementById('superSharedFrame');f.contentWindow.location.replace(f.src.split('#')[0]+'#'+theme+'-drawer')},theme);
  await new Promise(r=>setTimeout(r,120));
  const normal=await frame.$eval('.drawer-preview-item:not([hidden]) .drawer-preview-plate',e=>{let s=getComputedStyle(e);return {gradient:s.backgroundImage,shadow:s.boxShadow,control:s.backgroundColor}});
  const colors=normal.gradient.match(/rgb\([^)]*\)/g).map(rgba);assert.deepEqual(colors,[value(prefix+'_GRADIENT_START'),value(prefix+'_GRADIENT_END')]);
  assert.equal(rgba(normal.control),value(prefix+'_CARD'));
  let shadows=normal.shadow.match(/rgba?\([^)]*\)/g).map(rgba);assert.deepEqual(shadows,[value(prefix+'_RAISED_LIGHT'),value(prefix+'_RAISED_SHADOW')]);
  const pos=await frame.$eval('.drawer-preview-item:not([hidden]) .drawer-preview-plate',e=>{let r=e.getBoundingClientRect();return {x:r.left+r.width/2,y:r.top+r.height/2}});
  const frameRect=await page.$eval('#superSharedFrame',e=>e.getBoundingClientRect().toJSON());
  const inner=await frame.evaluate(()=>({w:innerWidth,h:innerHeight}));
  const scale=frameRect.width/inner.w;
  await page.mouse.move(frameRect.left+pos.x*scale,frameRect.top+pos.y*scale);await page.mouse.down();
  const active=await frame.$eval('.drawer-preview-item:not([hidden]) .drawer-preview-plate',e=>getComputedStyle(e).boxShadow);
  await page.mouse.move(0,0);await page.mouse.up();
  shadows=active.match(/rgba?\([^)]*\)/g).map(rgba);assert.deepEqual(shadows,[value(prefix+'_INSET_SHADOW'),value(prefix+'_INSET_LIGHT')]);
 }
 console.log('Computed shared drawer plates, gradients, raised and pressed shadow colors match Android constants');
} finally {await browser.close();}

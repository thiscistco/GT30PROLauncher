import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {pathToFileURL} from 'node:url';
import {resolve} from 'node:path';
const source=readFileSync('app/src/main/java/com/gt30pro/launcher/RefinedSurfaceStyle.java','utf8');
const value=name=>{let m=source.match(new RegExp('\\b'+name+'=0x([0-9A-F]{8})'));assert(m,name);return parseInt(m[1],16)>>>0};
const rgba=s=>{let n=s.match(/[\d.]+/g).map(Number);return (((Math.round((n[3]??1)*255)<<24) | n[0]<<16 | n[1]<<8 | n[2])>>>0)};
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 const page=await browser.newPage();await page.setViewport({width:1000,height:1000});await page.goto(pathToFileURL(resolve('preview/index.html')).href);await page.click('#tabSuper');
 for(const [theme,prefix] of [['light','LIGHT'],['dark','DARK']]) {
  await page.evaluate(theme=>document.querySelector('#superPage').dataset.theme=theme,theme);
  let normal=await page.$eval('#openTimetableModule',e=>{let s=getComputedStyle(e);return {gradient:s.backgroundImage,shadow:s.boxShadow,control:s.backgroundColor}});
  const colors=normal.gradient.match(/rgb\([^)]*\)/g).map(rgba);assert.deepEqual(colors,[value(prefix+'_GRADIENT_START'),value(prefix+'_GRADIENT_END')]);
  assert.equal(rgba(normal.control),value(prefix+'_CONTROL'));
  let shadows=normal.shadow.match(/rgba?\([^)]*\)/g).map(rgba);assert.deepEqual(shadows,[value(prefix+'_RAISED_LIGHT'),value(prefix+'_RAISED_SHADOW')]);
  const pos=await page.$eval('#openTimetableModule',e=>{let r=e.getBoundingClientRect();return {x:(r.left+r.right)/2,y:(r.top+r.bottom)/2}});
  await page.mouse.move(pos.x,pos.y);await page.mouse.down();const active=await page.$eval('#openTimetableModule',e=>getComputedStyle(e).boxShadow);await page.mouse.move(0,0);await page.mouse.up();
  shadows=active.match(/rgba?\([^)]*\)/g).map(rgba);assert.deepEqual(shadows,[value(prefix+'_INSET_SHADOW'),value(prefix+'_INSET_LIGHT')]);
 }
 console.log('Computed preview control gradients and raised/pressed shadow colors match Android constants');
} finally {await browser.close();}

import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
const root=process.env.PREVIEW_URL || 'http://127.0.0.1:4173/';
const snapshot=frame=>frame.evaluate(async()=>{
 await document.fonts.ready;
 const field=document.querySelector('.search-field'), input=document.querySelector('#superSearchInput'), icon=document.querySelector('.search-icon');
 const css=el=>{let s=getComputedStyle(el),r=el.getBoundingClientRect();return {width:r.width,height:r.height,x:r.left,y:r.top,color:s.color,background:s.backgroundColor,shadow:s.boxShadow,font:s.fontFamily,fontsize:s.fontSize,radius:s.borderRadius}};
 return {field:css(field),input:css(input),icon:css(icon),body:getComputedStyle(document.querySelector('main')).backgroundColor,viewport:innerWidth,loaded:document.fonts.check('700 14px Doto')};
});
try {
 for (const width of [320,390,768]) for(const theme of ['light','dark']) {
  const preview=await browser.newPage(), direct=await browser.newPage();
  await preview.setViewport({width,height:1000});await preview.goto(root,{waitUntil:'load'});await preview.click('#tabSuper');
  await preview.$eval('#superPage',(e,t)=>e.dataset.theme=t,theme);
  let frame=await (await preview.$('#superSharedFrame')).contentFrame();
  await frame.waitForFunction(t=>location.hash===(t==='dark'?'#dark':''),{},theme);
  let a=await snapshot(frame);await direct.setViewport({width:a.viewport,height:800});await direct.goto(new URL('super-app.html'+(theme==='dark'?'#dark':''),root).href,{waitUntil:'load'});
  let b=await snapshot(direct);assert.deepEqual(a,b);
  assert.equal(await frame.$$eval('.search-icon circle',nodes=>nodes.length),33);assert.equal(await frame.$$eval('.search-icon path',nodes=>nodes.length),0);assert(a.loaded);assert(a.field.shadow.includes('inset'));assert.equal(a.field.height,48);assert.equal(a.icon.width,18);
  assert.equal(a.input.fontsize,'14px');assert(a.input.font.includes('Doto'));assert(a.field.x>=20);
  await frame.type('#superSearchInput','Catatan 123');assert.equal(await frame.$eval('#superSearchInput',e=>e.value),'Catatan 123');
  assert.equal(await frame.$eval('main',e=>e.querySelectorAll('button,li').length),0);
  const focused=await frame.$eval('.search-field',e=>getComputedStyle(e).outlineStyle);assert.notEqual(focused,'none');
  await frame.$eval('#superSearchInput',e=>e.select());await preview.keyboard.press('Backspace');assert.equal(await frame.$eval('#superSearchInput',e=>e.value),'');
  await preview.keyboard.press('Escape');await preview.waitForFunction(()=>document.querySelector('#superPage').hidden);
  // Zoom affects both the shared header and hit target, without changing the search field's CSS geometry.
  await preview.click('#tabSuper');await preview.click('#deviceZoomIn');
  frame=await (await preview.$('#superSharedFrame')).contentFrame();await frame.type('#superSearchInput','Zoom');assert.equal(await frame.$eval('#superSearchInput',e=>e.value),'Zoom');
  assert.equal((await snapshot(frame)).field.height,48);await preview.keyboard.press('Escape');await preview.waitForFunction(()=>document.querySelector('#superPage').hidden);
  await direct.close();await preview.close();
 }
 console.log('Shared search WebView document: parity, font, inset, input, focus and back in both themes');
} finally {await browser.close();}

import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for(const width of [280,320,390,1000]) for(const theme of ['light','dark']) for(const dir of ['ltr','rtl']) {
  const p=await browser.newPage();await p.setViewport({width,height:844});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4183/');await p.evaluate(()=>document.fonts.ready);await p.click('#tabSuper');
  await p.evaluate(({theme,dir})=>{for(const id of ['superPage','drawerPage'])document.getElementById(id).dataset.theme=theme;document.querySelector('#superSharedFrame').contentDocument.documentElement.dir=dir;},{theme,dir});
  const frame=await(await p.$('#superSharedFrame')).contentFrame();await frame.waitForSelector('.search-field');await frame.waitForSelector('.drawer-preview-grid');
  async function geometry(){return frame.evaluate(()=>{
   const field=document.querySelector('.search-field'),i=document.querySelector('#superSearchInput'),icon=document.querySelector('.search-icon');
   const f=field.getBoundingClientRect(),r=icon.getBoundingClientRect(),input=i.getBoundingClientRect(),s=getComputedStyle(field),isRTL=getComputedStyle(i).direction==='rtl';
   return {fieldWidth:f.width,iconWidth:r.width,square:r.width/r.height,start:isRTL?f.right-r.right:r.left-f.left,
     end:isRTL?r.left-f.left:f.right-r.right,gap:isRTL?r.left-input.right:input.left-r.right,
     center:(r.top+r.bottom-input.top-input.bottom)/2,shadow:s.boxShadow,direction:getComputedStyle(i).direction,
     font:getComputedStyle(i).fontFamily,inside:r.left>=f.left&&r.right<=f.right&&input.left>=f.left&&input.right<=f.right};
  });}
  const check=a=>{const unit=a.iconWidth/(5.7*96/25.4);assert.equal(a.direction,dir);assert(a.iconWidth>0&&Math.abs(a.square-1)<.001);
    assert(Math.abs(a.center)<.1);assert(a.start>=5.9*unit,JSON.stringify(a));assert(a.end>=5.9*unit,JSON.stringify(a));
    assert(a.gap>=2.9*unit,JSON.stringify(a));assert(a.inside,JSON.stringify(a));assert.notEqual(a.shadow,'none');assert.match(a.font,/Nunito/);};
  const s=await geometry();check(s);
  await frame.type('#superSearchInput','Pencarian yang sangat panjang untuk memastikan teks tetap aman di dalam kolom');
  assert.equal(await frame.$eval('#superSearchInput',e=>e.value),'Pencarian yang sangat panjang untuk memastikan teks tetap aman di dalam kolom');check(await geometry());
  await frame.$eval('#openAppDrawer',e=>e.click());await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);
  const d=await geometry();check(d);assert(Math.abs(d.start-s.start)<.1&&Math.abs(d.end-s.end)<.1&&Math.abs(d.gap-s.gap)<.1);
  await p.close();
 }
 console.log('Shared search icon and text clear inset shadows, centered and mirrored in both themes and responsive widths');
}finally{await browser.close();}
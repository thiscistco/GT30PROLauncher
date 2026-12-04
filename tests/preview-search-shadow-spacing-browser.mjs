import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for(const width of [280,320,390,1000]) for(const theme of ['light','dark']) for(const dir of ['ltr','rtl']) {
  const p=await browser.newPage();await p.setViewport({width,height:844});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.goto(pathToFileURL(resolve('preview/index.html')).href);await p.evaluate(()=>document.fonts.ready);await p.click('#tabSuper');
  await p.evaluate(({theme,dir})=>{for(const id of ['superPage','drawerPage']){document.getElementById(id).dataset.theme=theme;document.getElementById(id).dir=dir;}},{theme,dir});
  async function geometry(page,input,back){return p.evaluate((page,input,back)=>{
   const i=document.querySelector(input),icon=document.querySelector(page+' .super-search-icon'),backIcon=document.querySelector(back+' span'),f=i.getBoundingClientRect(),r=icon.getBoundingClientRect(),a=backIcon.getBoundingClientRect(),s=getComputedStyle(i), isRTL=s.direction==='rtl';
   let start=isRTL?f.right-r.right:r.left-f.left,end=parseFloat(s.paddingInlineEnd),textStart=parseFloat(s.paddingInlineStart),gap=textStart-start-r.width;
   return {fieldWidth:f.width,iconWidth:r.width,ratio:r.width/a.width,start,end,gap,center:(r.top+r.bottom-f.top-f.bottom)/2,shadow:s.boxShadow,direction:s.direction,pad:textStart,font:s.fontFamily};
  },page,input,back)}
  const check=a=>{let dp=a.iconWidth/18;assert.equal(a.direction,dir);assert(Math.abs(a.ratio-.75)<.002);assert(Math.abs(a.center)<.1);assert(a.start>=13.9*dp && a.end>=13.9*dp,JSON.stringify(a));assert(a.gap>=3.9*dp,JSON.stringify(a));assert(a.fieldWidth>a.pad+a.end+4,JSON.stringify(a));assert.notEqual(a.shadow,'none');assert.match(a.font,/Doto/);};
  let s=await geometry('#superPage','#superSearch','#superBack');check(s);
  await p.type('#superSearch','Pencarian yang sangat panjang untuk memastikan teks tetap aman di dalam kolom');assert.equal(await p.$eval('#superSearch',e=>e.value),'Pencarian yang sangat panjang untuk memastikan teks tetap aman di dalam kolom');check(await geometry('#superPage','#superSearch','#superBack'));
  await p.click('#dockDrawer');let d=await geometry('#drawerPage','#drawerSearch','#drawerBack');check(d);assert(Math.abs(d.start-s.start)<.1&&Math.abs(d.end-s.end)<.1&&Math.abs(d.gap-s.gap)<.1);
  await p.close();
 }
 console.log('Search icon and text clear inset shadows, centered and mirrored in both themes and responsive widths');
}finally{await browser.close();}

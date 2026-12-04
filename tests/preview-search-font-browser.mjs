import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox'],headless:true});
try {
 for(const width of [320,380,1000]) for(const dark of [false,true]) {
  const p=await b.newPage();await p.setViewport({width,height:950});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await p.goto(pathToFileURL(resolve('preview/index.html')).href);await p.evaluate(()=>document.fonts.ready);await p.click('#tabSuper');
  if(dark)await p.evaluate(()=>{document.querySelector('#superPage').dataset.theme='dark';document.querySelector('#drawerPage').dataset.theme='dark'});
  async function check(page,input,back){return p.evaluate((page,input,back)=>{
   let i=document.querySelector(input), icon=document.querySelector(page+' .super-search-icon'), btn=document.querySelector(back+' span');let r=icon.getBoundingClientRect(),f=i.getBoundingClientRect(),a=btn.getBoundingClientRect(),cs=getComputedStyle(i);
   return {ratio:r.width/a.width,square:r.width/r.height,center:(r.top+r.bottom-f.top-f.bottom)/2,start:r.left-f.left,pad:parseFloat(cs.paddingLeft),iconWidth:r.width,family:cs.fontFamily,size:cs.fontSize,weight:cs.fontWeight,placeholder:getComputedStyle(i,'::placeholder').fontFamily,loaded:document.fonts.check('12px Doto')};
  },page,input,back)}
  let a=await check('#superPage','#superSearch','#superBack');assert(Math.abs(a.ratio-.75)<.002 && Math.abs(a.square-1)<.001);assert(Math.abs(a.center)<.1);assert(a.start>=0 && a.pad>=a.start+a.iconWidth);assert.match(a.family,/Doto/);assert.match(a.placeholder,/Doto/);assert(a.loaded);
  await p.type('#superSearch','Jam');assert.equal(await p.$eval('#superSearch',e=>e.value),'Jam');assert(!(await p.$eval('#superSuggestions',e=>e.hidden)));await p.click('#dockDrawer');
  let d=await check('#drawerPage','#drawerSearch','#drawerBack');assert(Math.abs(d.ratio-.75)<.002 && Math.abs(d.square-1)<.001);assert(Math.abs(d.center)<.1);assert(d.start>=0 && d.pad>=d.start+d.iconWidth);assert.equal(d.family,a.family);assert.equal(d.size,a.size);assert.equal(d.weight,a.weight);assert.match(d.placeholder,/Doto/);
  const body=await p.$eval('body',e=>getComputedStyle(e).fontFamily);assert.match(body,/Doto/);await p.close();
 }
 console.log('Search icon 18:24 Android proportion, centering, Doto font and search behavior across widths/themes OK');
} finally {await b.close();}

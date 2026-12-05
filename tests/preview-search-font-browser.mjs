import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox'],headless:true});
try {
 for(const width of [320,380,1000]) for(const dark of [false,true]) {
  const p=await b.newPage();await p.setViewport({width,height:950});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4183/');await p.evaluate(()=>document.fonts.ready);await p.click('#tabSuper');
  if(dark)await p.evaluate(()=>{document.querySelector('#superPage').dataset.theme='dark';document.querySelector('#drawerPage').dataset.theme='dark';});
  const frame=await(await p.$('#superSharedFrame')).contentFrame();await frame.waitForSelector('.search-field');await frame.waitForSelector('.drawer-preview-grid');
  async function check(){return frame.evaluate(()=>{
   const field=document.querySelector('.search-field'),i=document.querySelector('#superSearchInput'),icon=document.querySelector('.search-icon');
   const r=icon.getBoundingClientRect(),f=i.getBoundingClientRect(),box=field.getBoundingClientRect(),cs=getComputedStyle(i);
   return {square:r.width/r.height,center:(r.top+r.bottom-f.top-f.bottom)/2,start:r.left-box.left,end:box.right-r.right,
     inside:r.left>=box.left&&r.right<=box.right,iconWidth:r.width,family:cs.fontFamily,size:cs.fontSize,weight:cs.fontWeight,
     placeholder:getComputedStyle(i,'::placeholder').fontFamily,loaded:document.fonts.check('12px Nunito')};
  });}
  const a=await check();
  assert(a.iconWidth>0 && Math.abs(a.square-1)<.001);assert(Math.abs(a.center)<.1);assert(a.start>=0 && a.end>=0 && a.inside);
  assert.match(a.family,/Nunito/);assert.match(a.placeholder,/Nunito/);assert(a.loaded);
  await frame.type('#superSearchInput','Jam');assert.equal(await frame.$eval('#superSearchInput',e=>e.value),'Jam');
  await frame.$eval('#openAppDrawer',e=>e.click());await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);
  const d=await check();assert.equal(d.family,a.family);assert.equal(d.size,a.size);assert.equal(d.weight,a.weight);assert.match(d.placeholder,/Nunito/);
  assert(Math.abs(d.iconWidth-a.iconWidth)<.01);assert(Math.abs(d.center)<.1);
  await p.close();
 }
 console.log('Shared search: square line icon, centering and Nunito input/placeholder across modes, themes and widths OK');
} finally {await b.close();}
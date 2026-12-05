import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try{
 const p=await browser.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4183/');await p.click('#tabSuper');
 const f=await(await p.$('#superSharedFrame')).contentFrame();await f.waitForSelector('.drawer-preview-area');
 await f.$eval('#openAppDrawer',e=>e.click());await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);
 const state=()=>f.$eval('.drawer-preview-area',e=>({page:+e.dataset.page,pages:+e.dataset.pages,capacity:+e.dataset.capacity,rect:e.getBoundingClientRect().toJSON(),items:[...e.querySelectorAll('.drawer-preview-item:not([hidden])')].map(x=>({name:x.textContent,r:x.getBoundingClientRect().toJSON()}))}));
 const mm=96/25.4;
 async function swipe(left){let frame=await p.$eval('#superSharedFrame',e=>e.getBoundingClientRect().toJSON()),a=await state();let scale=frame.width/(await f.evaluate(()=>innerWidth)),y=frame.top+(a.rect.top+Math.min(a.rect.height/2,110))*scale,x=frame.left+(a.rect.left+a.rect.width/2)*scale;await p.mouse.move(x,y);await p.mouse.down();await p.mouse.move(x+(left?-90:90)*scale,y,{steps:5});await p.mouse.up();}
 for(const [size,scale] of [['small',.8],['medium',1],['large',1.1]]){
  // Drive the outer screen and the shared iframe together, mirroring the
  // preview's own appearance wiring, so the native-style voice FAB scales
  // with the dock/search surface.
  await p.evaluate(s=>{document.querySelector('.screen').dataset.buttonSize=s},size);
  await f.evaluate(s=>document.documentElement.dataset.buttonSize=s,size);await new Promise(r=>setTimeout(r,80));
  const geometry=await f.evaluate(()=>({search:document.querySelector('.search-field').getBoundingClientRect().toJSON(),plate:document.querySelector('.drawer-preview-item:not([hidden]) .drawer-preview-plate').getBoundingClientRect().toJSON(),glyph:document.querySelector('.drawer-preview-item:not([hidden]) .drawer-preview-icon').getBoundingClientRect().toJSON(),switchLeft:document.querySelector('.page-switch').getBoundingClientRect().left,frameWidth:innerWidth}));
  const outer=await p.evaluate(()=>{const fab=document.getElementById('appVoiceFab').getBoundingClientRect(),screen=document.querySelector('.screen').getBoundingClientRect(),frame=document.getElementById('superSharedFrame').getBoundingClientRect();return {fabRightGap:screen.right-fab.right,frameLeft:frame.left,frameWidth:frame.width};});
  const z=outer.frameWidth/geometry.frameWidth;
  assert(Math.abs(geometry.search.left-geometry.switchLeft)<.6,'search bar starts at the page switch visual left edge');assert(Math.abs((geometry.frameWidth-geometry.search.right)*z-outer.fabRightGap)<.75,'search bar ends at the voice button visual right edge');assert(Math.abs(geometry.plate.width-12.5*mm*scale)<.1 && Math.abs(geometry.plate.height-12.5*mm*scale)<.1,'app plate is 12.5x12.5mm at Medium');assert(Math.abs(geometry.glyph.width-9.375*mm*scale)<.1,'glyph retains 75% proportion');
  for(let i=0;i<5;i++){let s=await state();assert(s.items.length<=35 && s.capacity<=35);assert(s.items.every(x=>x.r.top>=s.rect.top-1 && x.r.bottom<=s.rect.bottom+1),'all rows stay in viewport');let rows=new Set(s.items.map(x=>Math.round(x.r.top)));assert(rows.size<=7);let columns=new Set(s.items.map(x=>Math.round(x.r.left)));assert(columns.size<=5);if(s.page===s.pages)break;await f.evaluate(()=>document.drawerPreviewMove(1));}
  await f.evaluate(()=>document.drawerPreviewReset());await new Promise(r=>setTimeout(r,40));
 }
 let s=await state();assert(s.pages>=2);
 let seen=[];for(let i=0;i<s.pages;i++){let t=await state();seen.push(...t.items.map(x=>x.name));if(i<t.pages-1)await f.evaluate(()=>document.drawerPreviewMove(1));}assert.equal(seen.length,55);assert.equal(new Set(seen).size,55);assert.equal(seen[seen.length-1],'Folder tersembunyi','special folder is the final app-style item');s=await state();assert.equal(await f.$('.drawer-preview-pagination'),null,'no visible paging arrows or page label');assert.equal(await f.evaluate(()=>document.drawerPreviewMove(1)),false,'final page has no next drawer page');await swipe(true);await p.waitForFunction(()=>!document.querySelector('#superPage').hidden);assert.equal(await p.$eval('#drawerPage',e=>e.hidden),true,'left from final page opens Super App');
 await f.$eval('#openAppDrawer',e=>e.click());await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);assert.equal((await state()).page,1,'returning from Super App starts at first drawer page');
 for(let i=1;i<s.pages;i++)await f.evaluate(()=>document.drawerPreviewMove(1));assert.equal((await state()).page,s.pages,'keyboard-accessible paging reaches final page');s=await state();let first=s.items.map(x=>x.name);await swipe(false);s=await state();assert.equal(s.page,s.pages-1);assert(!s.items.some(x=>first.includes(x.name)));await swipe(true);s=await state();assert.equal(s.page,s.pages);await swipe(true);await p.waitForFunction(()=>!document.querySelector('#superPage').hidden);
 await f.$eval('#openAppDrawer',e=>e.click());await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);assert.equal((await state()).page,1);
 await f.$eval('#superSearchInput',e=>{e.value='Kamera';e.dispatchEvent(new Event('input',{bubbles:true}));});s=await state();assert.equal(s.items.length,1);assert.equal(s.page,1);assert.equal(s.pages,1);assert.equal(await f.evaluate(()=>document.drawerPreviewMove(1)),false);await swipe(true);await p.waitForFunction(()=>!document.querySelector('#superPage').hidden);assert.equal(await p.$eval('#drawerPage',e=>e.hidden),true,'a single final page also opens Super App');
 await f.$eval('#openAppDrawer',e=>e.click());await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);
 await f.$eval('#superSearchInput',e=>{e.value='';e.dispatchEvent(new Event('input',{bubbles:true}));});s=await state();assert.equal(s.page,1);assert(s.pages>1);
 await p.close();console.log('Drawer 12.5mm buttons, switch-aligned searchbar, paging, final-page left swipe to Super App and filtering OK');
}finally{await browser.close();}

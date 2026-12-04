import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try{
 const p=await browser.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4183/');await p.click('#tabSuper');
 const f=await(await p.$('#superSharedFrame')).contentFrame();await f.waitForSelector('.drawer-preview-area');
 await f.$eval('#openAppDrawer',e=>e.click());await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);
 const state=()=>f.$eval('.drawer-preview-area',e=>({page:+e.dataset.page,pages:+e.dataset.pages,capacity:+e.dataset.capacity,rect:e.getBoundingClientRect().toJSON(),items:[...e.querySelectorAll('.drawer-preview-item:not([hidden])')].map(x=>({name:x.textContent,r:x.getBoundingClientRect().toJSON()}))}));
 async function swipe(left){let frame=await p.$eval('#superSharedFrame',e=>e.getBoundingClientRect().toJSON()),a=await state();let scale=frame.width/(await f.evaluate(()=>innerWidth)),y=frame.top+(a.rect.top+Math.min(a.rect.height/2,110))*scale,x=frame.left+(a.rect.left+a.rect.width/2)*scale;await p.mouse.move(x,y);await p.mouse.down();await p.mouse.move(x+(left?-90:90)*scale,y,{steps:5});await p.mouse.up();}
 for(const size of ['small','medium','large']){
  await f.evaluate(s=>document.documentElement.dataset.buttonSize=s,size);await new Promise(r=>setTimeout(r,80));
  for(let i=0;i<5;i++){let s=await state();assert(s.items.length<=25 && s.capacity<=25);assert(s.items.every(x=>x.r.top>=s.rect.top-1 && x.r.bottom<=s.rect.bottom+1),'all rows stay in viewport');let rows=new Set(s.items.map(x=>Math.round(x.r.top)));assert(rows.size<=5);let columns=new Set(s.items.map(x=>Math.round(x.r.left)));assert(columns.size<=5);if(s.page===s.pages)break;await f.$eval('.drawer-preview-pagination button:last-child',e=>e.click());}
  await f.evaluate(()=>document.drawerPreviewReset());await new Promise(r=>setTimeout(r,40));
 }
 let s=await state();assert(s.pages>=3);
 let seen=[];for(let i=0;i<s.pages;i++){let t=await state();seen.push(...t.items.map(x=>x.name));if(i<t.pages-1)await f.$eval('.drawer-preview-pagination button:last-child',e=>e.click());}assert.equal(seen.length,54);assert.equal(new Set(seen).size,54);s=await state();assert.match(await f.$eval('.drawer-preview-pagination button:last-child',e=>e.getAttribute('aria-label')),/pertama/);await swipe(true);assert.equal((await state()).page,1,'left from final page wraps to first');assert.equal(await p.$eval('#drawerPage',e=>e.hidden),false,'wrap stays in drawer');
 for(let i=1;i<s.pages;i++)await f.$eval('.drawer-preview-pagination button:last-child',e=>e.click());await f.$eval('.drawer-preview-pagination button:last-child',e=>e.click());assert.equal((await state()).page,1,'accessible next button wraps too');s=await state();let first=s.items.map(x=>x.name);await swipe(true);s=await state();assert.equal(s.page,2);assert(!s.items.some(x=>first.includes(x.name)));await swipe(true);assert.equal((await state()).page,3);await swipe(false);assert.equal((await state()).page,2);await swipe(false);assert.equal((await state()).page,1);await swipe(false);await p.waitForFunction(()=>!document.querySelector('#superPage').hidden);
 await f.$eval('#openAppDrawer',e=>e.click());await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);assert.equal((await state()).page,1);
 await f.$eval('#superSearchInput',e=>{e.value='Kamera';e.dispatchEvent(new Event('input',{bubbles:true}));});s=await state();assert.equal(s.items.length,1);assert.equal(s.page,1);assert.equal(s.pages,1);assert.equal(await f.$eval('.drawer-preview-pagination button:last-child',e=>e.disabled),true);await swipe(true);assert.equal((await state()).page,1,'single page stays put');assert.equal(await p.$eval('#drawerPage',e=>e.hidden),false);
 await f.$eval('#superSearchInput',e=>{e.value='';e.dispatchEvent(new Event('input',{bubbles:true}));});s=await state();assert.equal(s.page,1);assert(s.pages>1);
 await p.close();console.log('Drawer maximum five rows/columns, responsive pages, real swipes, bounds and filtering OK');
}finally{await browser.close();}

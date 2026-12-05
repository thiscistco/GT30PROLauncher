import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
const base=process.env.PREVIEW_URL||'http://127.0.0.1:4183/';
try{
 const page=await browser.newPage();await page.setViewport({width:900,height:1050});
 await page.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await page.goto(base);await page.click('#tabSuper');
 const frame=await (await page.$('#superSharedFrame')).contentFrame();
 await frame.waitForSelector('.drawer-preview-grid');
 assert.equal(await frame.$eval('.drawer-preview-area',e=>getComputedStyle(e).display),'none','no fixture in Super App');
 await frame.$eval('#openAppDrawer',e=>e.click());
 await page.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);
 for(const theme of ['light','dark'])for(const size of ['small','medium','large']){
  await page.evaluate(theme=>document.querySelector('#drawerPage').dataset.theme=theme,theme);
  await frame.evaluate(size=>document.documentElement.dataset.buttonSize=size,size);
  await frame.evaluate(()=>new Promise(resolve=>requestAnimationFrame(()=>requestAnimationFrame(resolve))));
  const state=await frame.evaluate(()=>{const area=document.querySelector('.drawer-preview-area'),grid=document.querySelector('.drawer-preview-grid'),notice=document.querySelector('.drawer-preview-notice'),first=grid.children[0],plate=first.querySelector('.drawer-preview-plate'),icon=first.querySelector('svg'),r=e=>e.getBoundingClientRect().toJSON();return {display:getComputedStyle(area).display,notice:notice.textContent,noticeVisible:getComputedStyle(notice).display,noticeRect:r(notice),dock:r(document.querySelector('.shared-dock')),first:r(first),plate:r(plate),icon:r(icon),label:r(first.querySelector('.drawer-preview-label')),labelDisplay:getComputedStyle(first.querySelector('.drawer-preview-label')).display,plateBackground:getComputedStyle(plate).backgroundColor,plateImage:getComputedStyle(plate).backgroundImage,plateShadow:getComputedStyle(plate).boxShadow,plateRadius:parseFloat(getComputedStyle(plate).borderRadius),areaBackground:getComputedStyle(area).backgroundColor,areaShadow:getComputedStyle(area).boxShadow,area:r(area),count:grid.children.length,columns:getComputedStyle(grid).gridTemplateColumns.split(' ').length,rowGap:parseFloat(getComputedStyle(grid).rowGap),columnGap:parseFloat(getComputedStyle(grid).columnGap),hGap:(()=>{const ps=[...grid.querySelectorAll('.drawer-preview-item:not([hidden]) .drawer-preview-plate')].map(e=>e.getBoundingClientRect().toJSON());const row=ps.filter(r=>Math.abs(r.top-ps[0].top)<1);return row.length>1?row[1].left-row[0].right:null;})(),vGap:(()=>{const ps=[...grid.querySelectorAll('.drawer-preview-item:not([hidden]) .drawer-preview-plate')].map(e=>e.getBoundingClientRect().toJSON());const col=ps.filter(r=>Math.abs(r.left-ps[0].left)<1);return col.length>1?col[1].top-col[0].bottom:null;})(),paddingTop:parseFloat(getComputedStyle(first).paddingTop),paddingLeft:parseFloat(getComputedStyle(first).paddingLeft),links:area.querySelectorAll('a,button,input').length,font:getComputedStyle(first.querySelector('.drawer-preview-label')).fontFamily,scrolled:area.scrollHeight>area.clientHeight};});
  assert.equal(state.display,'block');assert.equal(state.noticeVisible,'block');assert(state.hGap!==null&&state.vGap!==null&&Math.abs(state.hGap-state.vGap)<=1,'visible vertical and horizontal button gaps match');assert(Math.abs(state.paddingTop-state.paddingLeft)<.01,'vertical and horizontal item padding match');assert.match(state.notice,/contoh.*hanya preview/i);assert(state.noticeRect.bottom<=state.dock.top,'preview notice does not cover dock');assert(state.columns<=5,'drawer must have no more than five columns');assert.equal(state.count,55,'54 sample apps plus the final hidden-folder item');assert.equal(state.links,0,'grid items are not separate buttons or links');assert.match(state.font,/Nunito/);
  assert(Math.abs(state.plate.width-(10*96/25.4)*({small:.8,medium:1,large:1.1}[size]))<.1,'1 cm square icon button');assert(Math.abs(state.icon.width-state.plate.width*.75)<.1,'icon fits inside the 1 cm button');assert.notEqual(state.plateBackground,'rgba(0, 0, 0, 0)');assert.notEqual(state.plateImage,'none','raised plate has a theme gradient');assert(state.plateShadow.includes('10px'),'raised like the settings button');assert(state.plateShadow.includes('-5px -5px')&&state.plateShadow.includes('5px 6px'),'upper-left light and lower-right shade');assert(state.plateShadow.indexOf('-5px -5px')<state.plateShadow.indexOf('5px 6px'),'shadow direction is not reversed in dark mode');assert.match(state.plateShadow,/rgba\(0, 0, 0/,'lower-right shade is dark');assert.equal(state.plateBackground,theme==='dark'?'rgb(48, 53, 60)':'rgb(233, 234, 236)','plate uses the raised control surface, not the canvas');assert(Math.abs(state.plateRadius-state.plate.width*.25)<.1,'squircle corner');assert.equal(state.areaBackground,'rgba(0, 0, 0, 0)');assert.equal(state.areaShadow,'none');assert.equal(state.labelDisplay,'none');assert.equal(state.label.width,0);
  assert(state.first.left>=state.area.left && state.first.right<=state.area.right);
 }
 const order=await frame.evaluate(()=>{const items=[...document.querySelectorAll('.drawer-preview-item')];const last=items[items.length-1];return {last:last.dataset.folder==='true',label:last.querySelector('.drawer-preview-label').textContent,aria:last.getAttribute('aria-label'),icon:last.querySelector('svg').innerHTML};});
 assert.deepEqual(order,{last:true,label:'Folder tersembunyi',aria:'Folder tersembunyi; buka folder',icon:'<path d="M3 6h7l2 2h9v11H3z"></path>'});
 await frame.focus('#superSearchInput');await frame.type('#superSearchInput','kaMeRa');
 assert.deepEqual(await frame.$$eval('.drawer-preview-item:not([hidden])',es=>es.map(e=>e.textContent)),['Kamera']);
 await frame.$eval('#superSearchInput',e=>{e.value='tidak ada XYZ';e.dispatchEvent(new Event('input',{bubbles:true}));});
 assert.equal(await frame.$eval('.drawer-preview-empty',e=>e.hidden),false);
 await frame.$eval('#superSearchInput',e=>{e.value='';e.dispatchEvent(new Event('input',{bubbles:true}));});
 assert((await frame.$$eval('.drawer-preview-item:not([hidden])',es=>es.length))<=35);
 await frame.$eval('.drawer-preview-area',e=>{e.style.height='180px';});await new Promise(r=>setTimeout(r,50));assert((await frame.$$eval('.drawer-preview-item:not([hidden])',es=>es.length))<=10,'fewer rows on constrained viewport');
 await frame.$eval('#openSuperApp',e=>e.click());await page.waitForFunction(()=>!document.querySelector('#superPage').hidden);
 assert.equal(await frame.$eval('.drawer-preview-area',e=>getComputedStyle(e).display),'none');
 await frame.addStyleTag({url:base+'super-app-android.css'});await frame.evaluate(()=>location.hash='#light-drawer-idle');
 assert.equal(await frame.$eval('.drawer-preview-area',e=>getComputedStyle(e).display),'none','Android stylesheet also hides fixture');
 await page.close();console.log('Browser-only dummy apps, frameless grid, raised squircle 1cm buttons, fitted icons, hidden labels, seven-row pages, search and Android isolation OK');
}finally{await browser.close();}

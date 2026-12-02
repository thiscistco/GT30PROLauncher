import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for(const width of [320,390,768]) {
  const page=await browser.newPage();await page.setViewport({width,height:950});
  const errors=[];page.on('pageerror',error=>errors.push(error.message));
  await page.goto(process.env.PREVIEW_URL || 'http://127.0.0.1:4173/',{waitUntil:'load'});
  await page.evaluate(()=>{localStorage.setItem('gt30-calendar-events-v1','retain-this');localStorage.setItem('gt30_super_example_v1','retain-this');});
  await page.click('#tabSuper');
  for(const theme of ['light','dark']) {
   await page.$eval('#superPage',(el,t)=>el.dataset.theme=t,theme);
   const frame=await (await page.$('#superSharedFrame')).contentFrame();
   await frame.waitForFunction(t=>location.hash===(t==='dark'?'#dark':''),{},theme);
   const result=await page.evaluate(()=>{let pg=document.querySelector('#superPage'),frame=document.querySelector('#superSharedFrame'),p=pg.getBoundingClientRect(),f=frame.getBoundingClientRect(),visible=s=>{let e=document.querySelector(s),c=getComputedStyle(e);return c.display!=='none'&&e.getClientRects().length>0};return {page:[p.width,p.height],frame:[f.width,f.height],old:visible('#superGrid'),header:visible('#superBack'),dock:visible('#superDock'),voice:visible('#appVoiceFab')};});
   assert.equal(result.frame[0],result.page[0]);assert(result.frame[1]>0 && result.frame[1]<result.page[1]);assert(!result.old && !result.header && !result.dock && !result.voice);
   const inside=await frame.evaluate(async()=>{await document.fonts.ready;let field=document.querySelector('.search-field'),input=document.querySelector('#superSearchInput'),icon=document.querySelector('.search-icon'),r=field.getBoundingClientRect(),i=icon.getBoundingClientRect();return {color:getComputedStyle(document.querySelector('main')).backgroundColor,content:document.querySelector('main').children.length,search:getComputedStyle(field).boxShadow,icon:[i.width,i.height],rect:[r.width,r.height],font:getComputedStyle(input).fontFamily,loaded:document.fonts.check('700 14px Doto'),placeholder:input.placeholder,body:document.querySelector('main').textContent.trim()}});
   assert.equal(inside.color,theme==='light'?'rgb(229, 229, 229)':'rgb(41, 45, 50)');assert.equal(inside.content,2);assert.equal(inside.body,'Super App\n      App Drawer');assert(inside.search.includes('inset'));assert.deepEqual(inside.icon,[18,18]);assert.equal(inside.rect[1],48);assert.equal(inside.placeholder,'Cari...');assert(inside.font.includes('Doto') && inside.loaded);
  }
  // The shared input accepts text; a theme change does not discard the query.
  let frame=await (await page.$('#superSharedFrame')).contentFrame();
  await frame.type('#superSearchInput','Catatan');assert.equal(await frame.$eval('#superSearchInput',e=>e.value),'Catatan');
  await page.$eval('#superPage',e=>e.dataset.theme='light');await frame.waitForFunction(()=>location.hash==='');assert.equal(await frame.$eval('#superSearchInput',e=>e.value),'Catatan');
  await page.keyboard.press('Escape');await page.waitForFunction(()=>document.querySelector('#superPage').hidden);await page.click('#tabSuper');
  await page.$eval('.screen',el=>el.scrollIntoView({block:'center'}));
  const rect=await page.$eval('.screen',el=>{let r=el.getBoundingClientRect();return {left:r.left,top:r.top,width:r.width,height:r.height}});
  await page.mouse.move(rect.left+rect.width*.75,rect.top+rect.height*.5);await page.mouse.down();await page.mouse.move(rect.left+rect.width*.25,rect.top+rect.height*.5,{steps:5});await page.mouse.up();
  assert(await page.$eval('#drawerPage',e=>e.hidden));assert(!(await page.$eval('#superPage',e=>e.hidden)));
  await page.$eval('.phone-viewport',e=>{e.scrollLeft=e.scrollWidth;});
  const edge=await page.$eval('.screen',el=>{let r=el.getBoundingClientRect();return {left:r.left,top:r.top,width:r.width,height:r.height}});
  await page.mouse.move(edge.left+edge.width-2,edge.top+edge.height*.5);await page.mouse.down();await page.mouse.move(edge.left+edge.width*.7,edge.top+edge.height*.5,{steps:5});await page.mouse.up();assert(await page.$eval('#superPage',e=>e.hidden));
  await page.click('#tabSuper');await page.keyboard.press('Escape');assert(await page.$eval('#superPage',e=>e.hidden));
  const saved=await page.evaluate(()=>[localStorage.getItem('gt30-calendar-events-v1'),localStorage.getItem('gt30_super_example_v1')]);assert.deepEqual(saved,['retain-this','retain-this']);
  await page.click('#tabSuper');await page.click('#tabHome');assert(await page.$eval('#superPage',e=>e.hidden));
  await page.$eval('#clockLed',e=>e.scrollIntoView({block:'center'}));await page.click('#clockLed');assert(!(await page.$eval('#clockPage',e=>e.hidden)));
  assert(await page.$eval('#appVoiceFab',e=>getComputedStyle(e).display!=='none' && e.getClientRects().length>0));
  await page.keyboard.press('Escape');assert(await page.$eval('#clockPage',e=>e.hidden));
  await page.$eval('#homeDate',e=>e.scrollIntoView({block:'center'}));await page.click('#homeDate');assert(!(await page.$eval('#calendarPage',e=>e.hidden)));await page.keyboard.press('Escape');assert(await page.$eval('#calendarPage',e=>e.hidden));
  assert.deepEqual(errors,[]);
  await page.close();
 }
 console.log('Shared search header: themes, input, font, empty list, preserved data and exit paths at three sizes');
} finally {await browser.close();}

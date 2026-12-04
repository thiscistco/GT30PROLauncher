import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox'],headless:true});
try{
 const p=await browser.newPage();await p.setViewport({width:1000,height:950});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await p.goto(pathToFileURL(resolve('preview/index.html')).href);await p.evaluate(()=>{localStorage.removeItem('gt30_super_sort_v2');localStorage.removeItem('gt30_drawer_sort_v1')});await p.reload();await p.click('#tabSuper');
 await p.click('#superSort');assert.equal(await p.$eval('#superSort',e=>e.dataset.mode),'frequent');
 async function drag(selector,dx,dy){const a=await p.$eval(selector,e=>{let r=e.getBoundingClientRect();return {x:r.left+r.width/2,y:r.top+r.height/2}});await p.mouse.move(a.x,a.y);await p.mouse.down();await p.mouse.move(a.x+dx,a.y+dy,{steps:5});await p.mouse.up();}
 await drag('#superEmpty',-100,0);assert.equal(await p.$eval('#drawerPage',e=>e.hidden),false);
 assert.equal(await p.$eval('#drawerSort',e=>e.dataset.mode),'alphabetical');await p.click('#drawerSort');assert.equal(await p.$eval('#drawerSort',e=>e.dataset.mode),'frequent');
 await drag('#drawerPage p',100,0);assert.equal(await p.$eval('#superPage',e=>e.hidden),false);
 assert.equal(await p.$eval('#superSort',e=>e.dataset.mode),'frequent');await p.click('#superSort');
 await drag('#superEmpty',0,90);assert.equal(await p.$eval('#superPage',e=>e.hidden),false);
 await p.$eval('#openClockModule',e=>e.click());await drag('#clockPage',-100,0);assert.equal(await p.$eval('#clockPage',e=>e.hidden),false);await p.$eval('#clockBack',e=>e.click());
 await p.reload();await p.click('#tabSuper');assert.equal(await p.$eval('#superSort',e=>e.dataset.mode),'alphabetical');await p.click('#dockDrawer');assert.equal(await p.$eval('#drawerSort',e=>e.dataset.mode),'frequent');
 console.log('Page swipe, separate sort toggles and persistence OK');
}finally{await browser.close();}

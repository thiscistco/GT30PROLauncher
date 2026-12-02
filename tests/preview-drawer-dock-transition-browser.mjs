import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox'],headless:true});
try {
 const p=await b.newPage();await p.setViewport({width:800,height:950});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});await p.click('#tabSuper');
 async function click(outer,sel){let f=await(await p.$(outer)).contentFrame();let fr=await p.$eval(outer,e=>{let r=e.getBoundingClientRect();return {x:r.left,y:r.top,w:r.width}});let q=await f.$eval(sel,e=>{let r=e.getBoundingClientRect();return {x:r.left+r.width/2,y:r.top+r.height/2,w:innerWidth}});await p.mouse.click(fr.x+q.x*fr.w/q.w,fr.y+q.y*fr.w/q.w);}
 await click('#superSharedFrame','#openAppDrawer');await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);
 for(const s of ['#drawerBack','#drawerIcon','#drawerSearch','#drawerSort','#superDock','#appVoiceFab']) assert.equal(await p.$eval(s,e=>e.getClientRects().length),0,s);
 assert.equal(await p.$eval('#drawerPage',e=>e.getAnimations().length),0);
 await click('#drawerSharedFrame','#openSuperApp');await p.waitForFunction(()=>!document.querySelector('#superPage').hidden);
 await click('#superSharedFrame','#openAppDrawer');await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);
 await p.keyboard.press('Escape');await p.waitForFunction(()=>!document.querySelector('#superPage').hidden);
 await p.close();console.log('Drawer switch navigation, hidden legacy controls and reduced motion OK');
} finally {await b.close();}

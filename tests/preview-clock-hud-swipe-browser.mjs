import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try{
 for(const width of [320,390,1000]){
  const p=await b.newPage();await p.setViewport({width,height:844,hasTouch:true});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await p.goto(pathToFileURL(resolve('preview/index.html')).href);await p.click('#tabSuper');await p.click('#openClockModule');
  const tab=()=>p.$eval('#clockTabs',e=>e.dataset.selected);
  const swipe=async(dx,dy=0)=>{let d=await p.$eval('#clockHud',e=>{const r=e.getBoundingClientRect(),s=document.querySelector('.screen').getBoundingClientRect();return {x:(r.left+r.right)/2,y:r.top+Math.min(r.height/2,30),width:s.width}});await p.mouse.move(d.x,d.y);await p.mouse.down();await p.mouse.move(d.x+dx*d.width,d.y+dy*d.width,{steps:5});await p.mouse.up();};
  assert.equal(await tab(),'world');await swipe(-.2);assert.equal(await tab(),'alarm');await swipe(-.2);assert.equal(await tab(),'timer');await swipe(-.2);assert.equal(await tab(),'stopwatch');await swipe(-.2);assert.equal(await tab(),'stopwatch');
  await swipe(.2);assert.equal(await tab(),'timer');await swipe(.2);assert.equal(await tab(),'alarm');await swipe(.2);assert.equal(await tab(),'world');await swipe(.2);assert.equal(await tab(),'world');
  await swipe(-.03);await swipe(-.2,.2);assert.equal(await tab(),'world');
  // Pointer cancel and extra fingers never switch tabs.
  await p.evaluate(()=>{let h=document.querySelector('#clockHud');h.setPointerCapture=()=>{};let event=(type,id,primary,x)=>new PointerEvent(type,{bubbles:true,pointerId:id,isPrimary:primary,button:0,clientX:x,clientY:80});h.dispatchEvent(event('pointerdown',10,true,100));h.dispatchEvent(event('pointercancel',10,true,100));h.dispatchEvent(event('pointerup',10,true,0));h.dispatchEvent(event('pointerdown',11,true,100));document.dispatchEvent(event('pointerdown',12,false,100));h.dispatchEvent(event('pointerup',11,true,0));});assert.equal(await tab(),'world');
  await p.$eval('[data-clock-tab=timer]',e=>e.click());await p.click('#previewTimerAdd');await swipe(.2);assert.equal(await tab(),'timer');assert.equal(await p.$eval('#previewTimerForm',e=>e.hidden),false);await p.click('#previewTimerClose');await swipe(.2);assert.equal(await tab(),'alarm');
  await p.$eval('[data-clock-tab=world]',e=>e.click());await p.click('#previewCitiesButton');await swipe(-.2);assert.equal(await tab(),'world');assert.equal(await p.$eval('#previewCities',e=>e.hidden),false);await p.click('#previewCitiesClose');
  // Exercise real Chromium touch dispatch as well as mouse/pointer cancellation.
  const cdp=await p.createCDPSession(),r=await p.$eval('#clockHud',e=>{let a=e.getBoundingClientRect(),s=document.querySelector('.screen').getBoundingClientRect();return {x:(a.left+a.right)/2,y:a.top+Math.min(a.height/2,30),d:s.width*.2};});
  await cdp.send('Input.dispatchTouchEvent',{type:'touchStart',touchPoints:[{x:r.x,y:r.y}]});
  await cdp.send('Input.dispatchTouchEvent',{type:'touchMove',touchPoints:[{x:r.x-r.d,y:r.y}]});
  await cdp.send('Input.dispatchTouchEvent',{type:'touchEnd',touchPoints:[]});assert.equal(await tab(),'alarm');
  await cdp.send('Input.dispatchTouchEvent',{type:'touchStart',touchPoints:[{x:r.x,y:r.y}]});
  await cdp.send('Input.dispatchTouchEvent',{type:'touchMove',touchPoints:[{x:r.x+r.d,y:r.y}]});
  await cdp.send('Input.dispatchTouchEvent',{type:'touchEnd',touchPoints:[]});assert.equal(await tab(),'world');
  await cdp.detach();await p.close();
 }
 console.log('HUD swipes navigate in tab order, respect boundaries, cancellations, vertical gestures and open editors');
}finally{await b.close();}

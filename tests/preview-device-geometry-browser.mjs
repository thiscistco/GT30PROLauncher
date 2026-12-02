import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
const near=(actual,expected,tol=.02)=>assert(Math.abs(actual-expected)<tol,`${actual} vs ${expected}`);
const bodyWidth=75.8,bodyHeight=163.7,diag=6.78*25.4;
const screenWidth=diag*1224/Math.hypot(1224,2720), screenHeight=diag*2720/Math.hypot(1224,2720);
try {
 for (const width of [320,390,768,1280]) {
  const p=await browser.newPage(); await p.setViewport({width,height:1000});
  const errors=[];p.on('pageerror',e=>errors.push(e.message));
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});
  assert.equal(await p.$eval('#deviceZoomValue',e=>e.textContent),'50%');await p.click('#deviceZoomReset');
  const read=selector=>p.$eval(selector,phone=>{
   const rect=e=>{const r=e.getBoundingClientRect();return {x:r.x,y:r.y,width:r.width,height:r.height}};
   const screen=phone.querySelector('.screen'),camera=screen.querySelector('.punch-hole'),volume=phone.querySelector('.vol-up'),down=phone.querySelector('.vol-down'),power=phone.querySelector('.power');
   return {body:rect(phone),screen:rect(screen),camera:rect(camera),volume:rect(volume),power:rect(power),down:getComputedStyle(down).display,trigger1:getComputedStyle(phone,'::before').content,trigger2:getComputedStyle(phone,'::after').content};
  });
  const verify=(g)=>{
   let scale=g.body.width/bodyWidth, adjustment=52-4.65*scale;
   near(g.body.height,bodyHeight*scale-adjustment,.1);
   near(g.screen.width/scale,screenWidth);near(g.screen.height/scale,screenHeight-adjustment/scale);
   near((g.screen.x-g.body.x)/scale,(bodyWidth-screenWidth)/2);
   near((g.screen.y-g.body.y)/scale,3);near((g.body.y+g.body.height-g.screen.y-g.screen.height)/scale,bodyHeight-3-screenHeight);
   near((g.camera.x+g.camera.width/2-g.screen.x)/g.screen.width,.5,.0001);
   near(g.camera.width/scale,3.9);near(g.camera.height/scale,3.9);
   near((g.camera.y-g.screen.y)/scale,2.7);
   assert.equal(g.down,'none');near((g.volume.y-g.body.y)/scale,39.288-adjustment/scale);near(g.volume.height/scale,26.192);
   near((g.power.y-g.body.y)/scale,73.665-adjustment/scale);assert.notEqual(g.trigger1,'none');assert.notEqual(g.trigger2,'none');
  };
  const checkToolbar=async selector=>{
   const pos=await p.evaluate(selector=>{let d=document.querySelector(selector).getBoundingClientRect(), t=document.querySelector('#deviceToolbar'),r=t.getBoundingClientRect(),z=document.querySelector('#deviceZoomToolbar'),zr=z.getBoundingClientRect();return {bottom:d.bottom,top:r.top,display:getComputedStyle(t).display,inHeader:!!t.closest('header'),deviceTop:d.top,zoomBottom:zr.bottom,zoomDisplay:getComputedStyle(z).display,zoomInHeader:!!z.closest('header')};},selector);
   assert.notEqual(pos.display,'none');assert(!pos.inHeader);assert(pos.top>=pos.bottom,JSON.stringify(pos));
   assert.notEqual(pos.zoomDisplay,'none');assert(!pos.zoomInHeader);assert(pos.zoomBottom<=pos.deviceTop,JSON.stringify(pos));
  };
  let home=await read('.stage .phone');verify(home);await checkToolbar('.stage .phone');
  near(home.body.width,75.8*96/25.4*1.516,.1);
  await p.click('#tabSuper');verify(await read('.stage .phone'));await checkToolbar('.stage .phone');
  await p.click('#tabFarmEditor');const farm=await read('.farm-phone');verify(farm);await p.waitForFunction(()=>document.querySelector('#farmEditor').nextElementSibling?.id==='deviceToolbar' && document.querySelector('#farmEditor').previousElementSibling?.id==='deviceZoomToolbar');await checkToolbar('.farm-phone');
  if(width===320) { await p.click('#deviceScrollRight');assert(await p.$eval('#farmEditor',e=>e.scrollLeft>0)); }
  await p.click('#tabHome');assert(await p.$eval('#superPage',e=>e.hidden));await p.waitForFunction(()=>document.querySelector('.phone-viewport').nextElementSibling?.id==='deviceToolbar' && document.querySelector('.phone-viewport').previousElementSibling?.id==='deviceZoomToolbar');await checkToolbar('.stage .phone');
  // No responsive shrink: overflow is available within the phone viewport.
  let overflow=await p.$eval('.phone-viewport',e=>({width:e.clientWidth,scroll:e.scrollWidth}));
  if(width===320) assert(overflow.scroll>overflow.width);
  await p.$eval('.phone-viewport',e=>{e.scrollLeft=0;});
  await p.click('#deviceScrollRight');
  if(width===320) assert(await p.$eval('.phone-viewport',e=>e.scrollLeft>0));
  await p.click('#deviceScrollLeft');assert.equal(await p.$eval('.phone-viewport',e=>e.scrollLeft),0);
  // Height calibration still uses one physical unit after the top-edge adjustment.
  assert.equal(await p.$eval('#deviceMeasureDimension',e=>e.value),'height');
  await p.type('#deviceMeasured','150');await p.click('#deviceCalibration button[type=submit]');
  let corrected=await read('.stage .phone');near(corrected.body.height,home.body.height*163.7/150,.2);verify(corrected);
  await p.reload({waitUntil:'load'});assert.equal(await p.$eval('#deviceZoomValue',e=>e.textContent),'50%');await p.click('#deviceZoomReset');near((await read('.stage .phone')).body.width,corrected.body.width,.1);
  await p.click('#deviceCalibrationReset');near((await read('.stage .phone')).body.width,home.body.width,.1);
  await p.select('#deviceMeasureDimension','width');assert.match(await p.$eval('#deviceMeasuredLabel',e=>e.textContent),/Lebar/);
  await p.type('#deviceMeasured','70');await p.click('#deviceCalibration button[type=submit]');
  corrected=await read('.stage .phone');near(corrected.body.width,home.body.width*75.8/70,.2);verify(corrected);
  await p.click('#deviceCalibrationReset');
  assert.deepEqual(errors,[]);await p.close();
 }
 console.log('Adjusted phone height, fixed lower edge, estimated bezel/camera/buttons and preview modes at four widths OK');
} finally {await browser.close();}

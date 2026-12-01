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
  const read=selector=>p.$eval(selector,phone=>{
   const rect=e=>{const r=e.getBoundingClientRect();return {x:r.x,y:r.y,width:r.width,height:r.height}};
   const screen=phone.querySelector('.screen'),camera=screen.querySelector('.punch-hole'),volume=phone.querySelector('.vol-up'),down=phone.querySelector('.vol-down'),power=phone.querySelector('.power');
   return {body:rect(phone),screen:rect(screen),camera:rect(camera),volume:rect(volume),power:rect(power),down:getComputedStyle(down).display,trigger1:getComputedStyle(phone,'::before').content,trigger2:getComputedStyle(phone,'::after').content};
  });
  const verify=(g)=>{
   let scale=g.body.width/bodyWidth;near(g.body.height/g.body.width,bodyHeight/bodyWidth,.0002);
   near(g.screen.width/scale,screenWidth);near(g.screen.height/scale,screenHeight);
   near((g.screen.x-g.body.x)/scale,(bodyWidth-screenWidth)/2);
   near((g.screen.y-g.body.y)/scale,3);near((g.body.y+g.body.height-g.screen.y-g.screen.height)/scale,bodyHeight-3-screenHeight);
   near((g.camera.x+g.camera.width/2-g.screen.x)/g.screen.width,.5,.0001);
   near(g.camera.width/scale,3.9);near(g.camera.height/scale,3.9);
   near((g.camera.y-g.screen.y)/scale,2.7);
   assert.equal(g.down,'none');near((g.volume.y-g.body.y)/g.body.height,.24,.001);near(g.volume.height/g.body.height,.16,.001);
   near((g.power.y-g.body.y)/g.body.height,.45,.001);assert.notEqual(g.trigger1,'none');assert.notEqual(g.trigger2,'none');
  };
  let home=await read('.stage .phone');verify(home);
  near(home.body.width,75.8*96/25.4*1.516,.1);
  await p.click('#tabSuper');verify(await read('.stage .phone'));
  await p.click('#tabFarmEditor');const farm=await read('.farm-phone');verify(farm);
  if(width===320) { await p.click('#deviceScrollRight');assert(await p.$eval('#farmEditor',e=>e.scrollLeft>0)); }
  await p.click('#tabHome');assert(await p.$eval('#superPage',e=>e.hidden));
  // No responsive shrink: overflow is available within the phone viewport.
  let overflow=await p.$eval('.phone-viewport',e=>({width:e.clientWidth,scroll:e.scrollWidth}));
  if(width===320) assert(overflow.scroll>overflow.width);
  await p.$eval('.phone-viewport',e=>{e.scrollLeft=0;});
  await p.click('#deviceScrollRight');
  if(width===320) assert(await p.$eval('.phone-viewport',e=>e.scrollLeft>0));
  await p.click('#deviceScrollLeft');assert.equal(await p.$eval('.phone-viewport',e=>e.scrollLeft),0);
  await p.type('#deviceMeasuredWidth','70');await p.click('#deviceCalibration button[type=submit]');
  let corrected=await read('.stage .phone');near(corrected.body.width,home.body.width*75.8/70,.2);
  await p.reload({waitUntil:'load'});near((await read('.stage .phone')).body.width,corrected.body.width,.1);
  await p.click('#deviceCalibrationReset');near((await read('.stage .phone')).body.width,home.body.width,.1);
  assert.deepEqual(errors,[]);await p.close();
 }
 console.log('Phone body, calculated display, estimated bezel/camera/buttons and preview modes at four widths OK');
} finally {await browser.close();}

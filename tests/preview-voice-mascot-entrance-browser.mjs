import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {
 for(const edge of ['top','bottom']) {
  const p=await browser.newPage();await p.setViewport({width:1100,height:1050});await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/');
  await p.focus('#appVoiceFab');await p.keyboard.down('Alt');await p.keyboard.press(edge==='top'?'ArrowUp':'ArrowDown');await p.keyboard.up('Alt');
  await p.evaluate(()=>document.querySelector('#appVoiceFab').click());
  await p.waitForFunction(()=>!document.querySelector('#voiceRobotWrap').hidden);
  const data=await p.evaluate(()=>{
   let wrap=document.querySelector('#voiceRobotWrap'),moving=wrap.querySelector('.voice-robot-entrance'),shadow=wrap.querySelector('.voice-robot-shadow');
   let anim=moving.getAnimations()[0],sa=shadow.getAnimations()[0];anim.pause();sa.pause();
   const sample=(t)=>{anim.currentTime=t;sa.currentTime=t;let m=new DOMMatrix(getComputedStyle(moving).transform);return {y:m.m42,rotate:m.m12,shadow:getComputedStyle(shadow).opacity}};
   return {side:wrap.dataset.side,height:wrap.offsetHeight,overflow:getComputedStyle(wrap).overflow,a:sample(0),b:sample(150),c:sample(345.6),d:sample(480)};
  });
  const sign=edge==='top'?-1:1;assert.equal(data.side,edge==='top'?'below':'above');assert.equal(data.overflow,'hidden');
  assert(Math.abs(data.a.y-sign*data.height)<1,JSON.stringify(data));assert(data.b.y*sign>0);assert(data.c.y*sign<0 && Math.abs(data.c.y)<=6.1);assert(Math.abs(data.d.y)<.01);assert.equal(data.a.rotate,0);assert.equal(data.a.shadow,'0');
  await p.evaluate(()=>document.querySelector('#voiceCancel').click());assert(await p.$eval('#voiceRobotWrap',e=>e.hidden));
  assert.equal(await p.$eval('.voice-robot-entrance',e=>e.getAnimations().length),0);await p.close();
 }
 const p=await browser.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/');
 await p.evaluate(()=>document.querySelector('#appVoiceFab').click());
 assert(!(await p.$eval('#voiceRobotWrap',e=>e.hidden)));assert.equal(await p.$eval('.voice-robot-entrance',e=>e.getAnimations().length),0);
 await p.close();
 const dynamic=await browser.newPage();await dynamic.setViewport({width:1100,height:1050});await dynamic.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/');
 await dynamic.evaluate(()=>document.querySelector('#appVoiceFab').click());await dynamic.waitForFunction(()=>!document.querySelector('#voiceRobotWrap').hidden);
 await dynamic.evaluate(()=>document.querySelector('.voice-robot-entrance').getAnimations()[0].pause());
 await dynamic.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await dynamic.waitForFunction(()=>document.querySelector('.voice-robot-entrance').getAnimations().length===0 && !document.querySelector('#voiceRobotWrap').classList.contains('entering'));
 assert(!(await dynamic.$eval('#voiceRobotWrap',e=>e.hidden)));await dynamic.close();
 console.log('Mascot reveal is clipped, bounces gently, mirrors at top, cancels on close, and respects reduced motion');
}finally{await browser.close();}

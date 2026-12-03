import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {
 const p=await browser.newPage();await p.setViewport({width:1200,height:1100});await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/');
 await p.evaluate(()=>document.querySelector('#appVoiceFab').click());await p.waitForFunction(()=>!document.querySelector('#voiceRobotWrap').hidden);
 const result=await p.evaluate(()=>{
  let stage=document.querySelector('.voice-robot-stage'),blink=document.querySelector('.voice-robot-blink'),wrap=document.querySelector('#voiceRobotWrap'), text=document.querySelector('#voiceTranscript');
  let a=stage.getAnimations()[0],b=blink.getAnimations()[0];a.pause();b.pause();
  a.currentTime=0;let first=getComputedStyle(stage).transform;a.currentTime=1800;let middle=getComputedStyle(stage).transform;let matrix=new DOMMatrix(middle);let noRotation=Math.abs(matrix.b)<1e-7 && Math.abs(matrix.c)<1e-7 && Math.abs(matrix.a-matrix.d)<1e-7;
  b.currentTime=1800;let open=getComputedStyle(blink).opacity;
  a.currentTime=5000;let resting=getComputedStyle(stage).transform;
  let samples=[];for(let t=6080;t<6320;t+=10){a.currentTime=t;b.currentTime=t;samples.push([getComputedStyle(stage).transform,getComputedStyle(blink).opacity]);}
  let closed=samples[0][1];
  text.value='sedih';text.dispatchEvent(new Event('input',{bubbles:true}));let expr=document.querySelector('#voiceRobot').dataset.expression;
  return {first,middle,noRotation,open,closed,resting,samples,expr,shadow:getComputedStyle(document.querySelector('.voice-robot-shadow')).backgroundColor,clip:getComputedStyle(wrap).overflow,pointer:getComputedStyle(wrap).pointerEvents};
 });
 assert.notEqual(result.first,result.middle);assert(result.noRotation);assert.equal(result.open,'0');assert.equal(result.closed,'1');for(const [transform,opacity] of result.samples){assert.equal(transform,result.resting);assert.equal(opacity,'1');}assert.equal(result.expr,'sad');assert(result.shadow!=='rgba(0, 0, 0, 0)');assert.equal(result.pointer,'none');assert.equal(result.clip,'hidden');
 await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 const reduced=await p.evaluate(()=>({motion:getComputedStyle(document.querySelector('.voice-robot-stage')).animationName,blink:getComputedStyle(document.querySelector('.voice-robot-blink')).animationName,opacity:getComputedStyle(document.querySelector('.voice-robot-blink')).opacity}));
 assert.equal(reduced.motion,'none');assert.equal(reduced.blink,'none');assert.equal(reduced.opacity,'0');
 await p.evaluate(()=>document.querySelector('#voiceCancel').click());assert(await p.$eval('#voiceRobotWrap',e=>e.hidden));
 await p.close();console.log('Vertical float without sway, then blink without overlap, expression updates, reduced-motion and closing OK');
}finally{await browser.close();}

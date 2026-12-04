import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {
 for(const theme of ['light','dark'])for(const size of ['small','medium','large'])for(const viewport of [390,1100]){
  const p=await b.newPage();await p.setViewport({width:viewport,height:1000});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4182/');
  await p.evaluate(({theme,size})=>{document.querySelector('#superPage').dataset.theme=theme;document.querySelector('.screen').dataset.buttonSize=size;},{theme,size});
  await p.click('#mouthSimulator summary');await p.click('[data-face-expression="happy"]');
  const g=await p.evaluate(()=>{const r=s=>document.querySelector(s).getBoundingClientRect().toJSON();return {outer:r('#voiceReviewMouth'),inner:r('.voice-mouth-inner'),eye:r('#voiceReviewFrame'),panel:r('#voiceTranscript'),screen:r('.screen'),colors:[...document.querySelectorAll('#voiceReview button')].map(e=>getComputedStyle(e).color),curve:getComputedStyle(document.querySelector('#voiceReviewMouth')).clipPath};});
  assert(Math.abs(g.inner.left-g.outer.left-g.screen.width*2.5/70.66972)<1,'2.5 mm frame gap');
  assert(g.outer.width<=g.eye.width+1 && g.outer.bottom<=g.panel.bottom-g.screen.width*5/70.66972+1);
  assert.notEqual(g.colors[0],g.colors[1]);assert(g.curve.includes('voice-mouth-smile'));
  await p.click('#voiceCancel');await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);
  assert.equal(await p.$eval('#voiceReview',e=>e.dataset.expression),'neutral');await p.close();
 }
 console.log('Expression frames preserve model gap, bounds, eye colors and cleanup across themes, sizes and viewports');
}finally{await b.close();}

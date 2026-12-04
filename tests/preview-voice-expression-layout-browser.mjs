import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {
 for(const theme of ['light','dark'])for(const size of ['small','medium','large'])for(const viewport of [390,1100]){
  const p=await b.newPage();await p.setViewport({width:viewport,height:1000});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4182/');
  await p.evaluate(({theme,size})=>{document.querySelector('#superPage').dataset.theme=theme;document.querySelector('.screen').dataset.buttonSize=size;},{theme,size});
  await p.click('#mouthSimulator summary');await p.click('[data-face-expression="neutral"]');
  const idle=await p.evaluate(()=>{const r=s=>document.querySelector(s).getBoundingClientRect().toJSON();return {outer:r('#voiceReviewMouth'),inner:r('#voiceReviewMouth .voice-mouth-inner'),screen:r('.screen')};});
  for(const expression of ['happy','laugh','sad','guilt','surprised','love','angry','confused','wonder','fear']){
    await p.click(`[data-face-expression="${expression}"]`);
    const frames=await p.evaluate(()=>{const r=s=>document.querySelector(s).getBoundingClientRect().toJSON();return {outer:r('#voiceReviewMouth'),inner:r('#voiceReviewMouth .voice-mouth-inner'),screen:r('.screen'),fill:getComputedStyle(document.querySelector('#voiceReviewMouth .voice-mouth-inner')).backgroundColor};});
    for(const frame of ['outer','inner'])for(const dimension of ['left','top','width','height']){const origin=dimension==='left'||dimension==='top'?dimension:null;const actual=frames[frame][dimension]-(origin?frames.screen[origin]:0),expected=idle[frame][dimension]-(origin?idle.screen[origin]:0);assert(Math.abs(actual-expected)<.15,expression+' '+frame+' '+dimension+' stays idle size: '+actual+' vs '+expected);}
    assert.equal(frames.fill,'rgb(0, 0, 0)','black inner switch');
  }
  await p.click('[data-face-expression="happy"]');
  const g=await p.evaluate(()=>{const r=s=>document.querySelector(s).getBoundingClientRect().toJSON();return {outer:r('#voiceReviewMouth'),inner:r('#voiceReviewMouth .voice-mouth-inner'),eye:r('#voiceReviewFrame'),panel:r('#voiceTranscript'),screen:r('.screen'),colors:[...document.querySelectorAll('#voiceReview button')].map(e=>getComputedStyle(e).color),curve:getComputedStyle(document.querySelector('#voiceReviewMouth')).clipPath};});
  const lipGap=g.inner.left-g.outer.left;assert(lipGap>0 && lipGap<=g.screen.width*2.5/70.66972+1,'compact lip keeps a bounded frame gap');assert(Math.abs(lipGap-(g.inner.top-g.outer.top))<1,'uniform lip gap');
  assert(g.outer.width<=g.eye.width+1 && g.outer.bottom<=g.panel.bottom-g.screen.width*5/70.66972+1);
  assert.notEqual(g.colors[0],g.colors[1]);assert(g.curve.includes('voice-mouth-smile'));
  // Measure the actual clip silhouette, not just the element's unchanged CSS box:
  // the black switch must remain a broad filled frame rather than a thin line.
  const coverage=await p.evaluate(()=>{
    const canvas=document.createElement('canvas');canvas.width=400;canvas.height=100;const ctx=canvas.getContext('2d');
    return ['smile','frown','zigzag'].map(name=>{ctx.clearRect(0,0,400,100);ctx.setTransform(400,0,0,100,0,0);ctx.fill(new Path2D(document.querySelector('#voice-mouth-'+name+' path').getAttribute('d')));ctx.resetTransform();let pixels=ctx.getImageData(0,0,400,100).data,solid=0;for(let i=3;i<pixels.length;i+=4)if(pixels[i]>127)solid++;return solid/40000;});
  });
  for(const area of coverage)assert(area>.70,'expression must keep a broad black frame');
  await p.click('#voiceCancel');await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);
  assert.equal(await p.$eval('#voiceReview',e=>e.dataset.expression),'neutral');await p.close();
 }
 console.log('Expression frames preserve model gap, bounds, eye colors and cleanup across themes, sizes and viewports');
}finally{await b.close();}

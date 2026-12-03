import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
const near=(a,b,t=1)=>assert(Math.abs(a-b)<t,`${a} != ${b}`);
try{
 for(const reduced of [false,true]) {
  const p=await b.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:reduced?'reduce':'no-preference'}]);
  await p.evaluateOnNewDocument(()=>{window.micCount=0;window.ttsCount=0;window.SpeechRecognition=class{constructor(){micCount++}start(){}abort(){}};window.SpeechSynthesisUtterance=class{};Object.defineProperty(window,'speechSynthesis',{value:{getVoices(){return [{lang:'id-ID',localService:true}]},speak(){ttsCount++},cancel(){}}});});
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4182/');await p.click('#mouthSimulator summary');
  await p.click('[data-mouth-pose="yawn"]');await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);
  if(!reduced){
   await p.waitForSelector('#voiceReview.text-surface-open');
   await p.evaluate(()=>{const e=document.querySelector('#voiceReviewMouth');for(const a of e.getAnimations())if(a.constructor.name==='CSSTransition')a.finish();});
   const sample=await p.evaluate(()=>{
    const mouth=document.querySelector('#voiceReviewMouth'),inner=document.querySelector('.voice-mouth-inner');const anim=mouth.getAnimations().find(a=>a.constructor.name==='Animation');anim.pause();
    function at(t){anim.currentTime=t;const r=e=>e.getBoundingClientRect().toJSON();return {outer:r(mouth),inner:r(inner),panel:r(document.querySelector('#voiceTranscript')),screen:r(document.querySelector('.screen'))};}
    return [at(0),at(750)];
   });
   near(sample[0].outer.top,sample[1].outer.top);near(sample[0].inner.top,sample[1].inner.top,2);
   assert(sample[1].outer.height>sample[0].outer.height && sample[1].inner.height>sample[0].inner.height,'both frames open down');
   assert(sample[1].outer.bottom<=sample[1].panel.bottom-sample[1].screen.width*5/70.66972+1);
  }
  let widths=[];
  for(const pose of ['a','o','e','l','w','t','u','m','f']){
   await p.click(`[data-mouth-pose="${pose}"]`);
   await p.evaluate(()=>document.querySelector('#voiceReviewMouth').getAnimations().filter(a=>a.constructor.name==='CSSTransition').forEach(a=>a.finish()));
   const g=await p.evaluate(()=>{const r=s=>document.querySelector(s).getBoundingClientRect().toJSON();return {outer:r('#voiceReviewMouth'),inner:r('.voice-mouth-inner'),eye:r('#voiceReviewFrame'),panel:r('#voiceTranscript'),screen:r('.screen')};});
   near(g.inner.left-g.outer.left,g.outer.right-g.inner.right);near(g.inner.top-g.outer.top,g.outer.bottom-g.inner.bottom);
   assert(g.outer.width<=g.eye.width+1);assert(g.outer.bottom<=g.panel.bottom-g.screen.width*5/70.66972+1);widths.push(g.outer.width);
  }
  assert(new Set(widths.map(x=>Math.round(x))).size>=3,'visemes need visibly distinct widths');
  await p.click('[data-mouth-pose="talk"]');assert.match(await p.$eval('#mouthSimulationStatus',e=>e.textContent),/tanpa audio/);
  assert.equal(await p.evaluate(()=>micCount),0);assert.equal(await p.evaluate(()=>ttsCount),0);
  await p.click('[data-mouth-pose="stop"]');await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);
  await p.close();
 }
 console.log('Silent simulator: visemes, concentric frames, downward yawn, bounds and reduced motion OK');
}finally{await b.close();}

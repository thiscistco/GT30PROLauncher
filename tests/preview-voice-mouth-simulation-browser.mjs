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
    const mouth=document.querySelector('#voiceReviewMouth'),inner=document.querySelector('#voiceReviewMouth .voice-mouth-inner');const anim=mouth.getAnimations().find(a=>a.constructor.name==='Animation');anim.pause();
    function at(t){anim.currentTime=t;const r=e=>e.getBoundingClientRect().toJSON();return {outer:r(mouth),inner:r(inner),panel:r(document.querySelector('#voiceTranscript')),screen:r(document.querySelector('.screen'))};}
    return [at(0),at(180),at(450),at(756),at(1080),at(1350),at(1620),at(1799)];
   });
   for(const g of sample){near(sample[0].outer.top,g.outer.top);near(sample[0].inner.top,g.inner.top);near(sample[0].outer.left+sample[0].outer.width/2,g.outer.left+g.outer.width/2);assert(g.outer.bottom<=g.panel.bottom-g.screen.width*5/70.66972+1);}
   near(sample[2].inner.width,sample[2].inner.height,.1); // O
   assert(sample[3].inner.width>sample[2].inner.width && sample[3].inner.height>sample[5].inner.height,'A opens wider after O and returns to U');
   near(sample[3].outer.width,sample[4].outer.width);near(sample[3].outer.height,sample[4].outer.height);
   near(sample[2].outer.width,sample[5].outer.width);near(sample[2].outer.height,sample[5].outer.height);
   near(sample[1].outer.width,sample[6].outer.width);near(sample[1].outer.height,sample[6].outer.height);
   near(sample[0].outer.width,sample[7].outer.width);near(sample[0].outer.height,sample[7].outer.height);
   await p.evaluate(()=>document.querySelector('#voiceReviewMouth').getAnimations().find(a=>a.constructor.name==='Animation').finish());
   await p.waitForFunction(()=>document.querySelector('#voiceReview').classList.contains('yawn-eyes') && document.querySelector('#voiceCancel span').getAnimations().some(a=>a.constructor.name==='Animation'));
   const frames=await p.$eval('#voiceCancel span',e=>e.getAnimations().find(a=>a.constructor.name==='Animation').effect.getKeyframes().map(k=>k.transform));
   assert.deepEqual(frames,['scaleY(1)','scaleY(0.12)','scaleY(1)','scaleY(0.12)','scaleY(1)','scaleY(0.12)','scaleY(1)']);


  }
  let widths=[], dimensions={};
  for(const pose of ['ma','mi','mu','me','mo','na','ni','nu','ne','no']){
   await p.click(`[data-mouth-pose="${pose}"]`);
   await p.evaluate(()=>document.querySelector('#voiceReviewMouth').getAnimations().filter(a=>a.constructor.name==='CSSTransition').forEach(a=>a.finish()));
   const g=await p.evaluate(()=>{const r=s=>document.querySelector(s).getBoundingClientRect().toJSON();return {outer:r('#voiceReviewMouth'),inner:r('#voiceReviewMouth .voice-mouth-inner'),eye:r('#voiceReviewFrame'),eyeButton:r('#voiceCancel'),panel:r('#voiceTranscript'),screen:r('.screen')};});
   near(g.inner.left-g.outer.left,g.outer.right-g.inner.right);near(g.inner.top-g.outer.top,g.outer.bottom-g.inner.bottom);near(g.inner.left-g.outer.left,Math.min(g.screen.width*2.5/70.66972,g.eyeButton.width*.24/3,g.outer.width/2,g.outer.height/2));
   assert(g.outer.width<=g.eye.width+1);assert(g.outer.bottom<=g.panel.bottom-g.screen.width*5/70.66972+1);widths.push(g.outer.width);dimensions[pose]=[g.outer.width,g.outer.height];
   if(pose==='mo'){near(g.inner.width,g.inner.height,.1);assert(g.inner.width>1,'O is a visible circle');assert.equal(await p.$eval('#voiceReviewMouth .voice-mouth-inner',e=>getComputedStyle(e).borderRadius),'999px');}
  }
  assert(new Set(widths.map(x=>Math.round(x))).size>=3,'visemes need visibly distinct widths');
  for(const vowel of ['a','i','u','e','o']){near(dimensions['m'+vowel][0],dimensions['n'+vowel][0]);near(dimensions['m'+vowel][1],dimensions['n'+vowel][1]);}
  assert(dimensions.ma[1]>dimensions.mi[1]);assert(dimensions.mo[0]<dimensions.me[0]);
  let shapes={};
  for(const shape of ['a','o','e','l','w','t','u','m','f']){
   await p.click(`[data-mouth-pose="shape-${shape}"]`);
   await p.evaluate(()=>document.querySelector('#voiceReviewMouth').getAnimations().filter(a=>a.constructor.name==='CSSTransition').forEach(a=>a.finish()));
   shapes[shape]=await p.evaluate(()=>{let outer=document.querySelector('#voiceReviewMouth').getBoundingClientRect(),inner=document.querySelector('#voiceReviewMouth .voice-mouth-inner').getBoundingClientRect();return {width:outer.width,height:outer.height,iw:inner.width,ih:inner.height};});
  }
  near(shapes.o.iw,shapes.o.ih,.1);assert(shapes.u.iw<shapes.u.ih);assert(shapes.a.height>=shapes.m.height);
  assert(shapes.e.width>shapes.o.width && shapes.f.width>shapes.o.width);
  await p.click('[data-face-expression="neutral"]');
  await p.evaluate(()=>document.querySelector('#voiceReviewMouth').getAnimations().filter(a=>a.constructor.name==='CSSTransition').forEach(a=>a.finish()));
  const idle=await p.$eval('#voiceReviewMouth',e=>{let r=e.getBoundingClientRect();return [r.width,r.height]});near(idle[0],shapes.m.width);near(idle[1],shapes.m.height);
  for(const expression of ['happy','laugh','sad','guilt','surprised','love','angry','confused','wonder','fear','neutral']){
   await p.click(`[data-face-expression="${expression}"]`);
   const state=await p.evaluate(()=>({face:document.querySelector('#voiceReview').dataset.expression,mouth:document.querySelector('#voiceReviewMouth').dataset.expression,mask:getComputedStyle(document.querySelector('#voiceCancel span')).maskImage,curve:getComputedStyle(document.querySelector('#voiceReviewMouth')).clipPath,innerCurve:getComputedStyle(document.querySelector('#voiceReviewMouth .voice-mouth-inner')).clipPath,mark:getComputedStyle(document.querySelector('#voiceReviewMouth .voice-mouth-inner'),'::after').content,buttons:[...document.querySelectorAll('#voiceReview button')].map(e=>e.getAttribute('aria-label')),scales:[...document.querySelectorAll('#voiceReview button span')].map(e=>getComputedStyle(e).scale)}));
   assert.equal(state.face,expression);assert.equal(state.mouth,expression);
   if(['confused','wonder','fear'].includes(expression)){
    const motions=await p.$$eval('#voiceReview button span',eyes=>eyes.map(e=>e.getAnimations().filter(a=>a.constructor.name==='Animation').map(a=>({duration:a.effect.getTiming().duration,frames:a.effect.getKeyframes().length}))));
    if(reduced)assert.deepEqual(motions,[[],[]]);else for(const animations of motions)assert(animations.some(a=>a.duration===1200 && a.frames===5),'expression moves both eyes');
   }
   if(expression!=='neutral')assert(state.mask.includes('voice-eye-'+expression));
   const expectedCurve=['happy','love','laugh'].includes(expression)?'smile':expression==='confused'?'zigzag':['sad','angry','fear','guilt'].includes(expression)?'frown':null;
   if(expectedCurve){assert(state.curve.includes('voice-mouth-'+expectedCurve));assert(state.innerCurve.includes('voice-mouth-'+expectedCurve));}else assert.equal(state.curve,'none');
   assert(['none','normal'].includes(state.mark),'no mark inside lips');
   assert.deepEqual(state.buttons,['Batalkan dan selesaikan suara','Setujui dan selesaikan suara']);
   assert.equal(state.scales[0],'none');if(['angry','laugh'].includes(expression))assert.equal(state.scales[1],'-1 1');else assert.equal(state.scales[1],'none');
  }
  for(const [text,expected] of [['Saya senang membantu','happy'],['Saya tertawa bahagia','laugh'],['Haha lucu','laugh'],['Saya merasa bersalah','guilt'],['Saya menyesal','guilt'],['Tidak tertawa','neutral'],['Menyesal dan tertawa','neutral'],['Menyesal dan senang','neutral'],['Tertawa bahagia tetapi sedih','neutral'],['Tidak merasa bersalah','neutral'],['Turut berduka cita','sad'],['Wah kaget!','surprised'],['Kasih sayang','love'],['Saya kesal','angry'],['Saya bingung','confused'],['Saya heran','wonder'],['Saya takut','fear'],['Tidak takut','neutral'],['Bingung dan takut','neutral'],['Tidak senang','neutral'],['Sedih dan senang','neutral'],['Keselamatan jalan','neutral']]){
   await p.$eval('#faceReplyExample',(e,value)=>{e.value=value},text);await p.click('#simulateExpressionReply');
   assert.equal(await p.$eval('#voiceReview',e=>e.dataset.expression),expected,text);
   assert.equal(await p.$eval('#voiceTranscript',e=>e.value),text,'example text not changed');
  }
  await p.$eval('#faceReplyExample',e=>e.value='Saya senang membantu');await p.click('#simulateExpressionReply');
  assert.equal(await p.$eval('#voiceTranscript',e=>e.readOnly),true,'simulation text is not manually editable');assert.equal(await p.$('#voiceMouthEditor'),null,'manual mouth editor stays removed');
  if(!reduced){
   // Run a custom word one tick at a time without microphone, audio or timing races.
   await p.$eval('#mouthTalkExample',e=>e.value='moa');
   await p.evaluate(()=>{window.savedInterval=window.setInterval;window.setInterval=(fn,ms)=>{if(ms===100){window.wordTick=fn;return 0;}return window.savedInterval(fn,ms);};});
   await p.click('[data-mouth-pose="talk"]');
   await p.evaluate(()=>{for(const el of [document.querySelector('#voiceReviewFace'),document.querySelector('#voiceReviewMouth')])for(const a of el.getAnimations())if(a.constructor.name==='Animation')a.finish();});
   const word=[];
   for(let i=0;i<3;i++){await p.evaluate(()=>wordTick());word.push(await p.$eval('#voiceReviewMouth .voice-mouth-inner',e=>{let r=e.getBoundingClientRect();return [r.width,r.height,r.top];}));}
   near(word[0][2],word[1][2]);near(word[1][2],word[2][2]);near(word[0][0],word[0][1],.1);near(word[1][0],word[1][1],.1);
   assert(word[1][1]<word[0][1] && word[2][1]>word[1][1],'O syllable pulses before A syllable');
   await p.evaluate(()=>window.setInterval=window.savedInterval);
  }
  await p.click('[data-mouth-pose="talk"]');assert.match(await p.$eval('#mouthSimulationStatus',e=>e.textContent),/tanpa audio/);
  assert.equal(await p.evaluate(()=>micCount),0);assert.equal(await p.evaluate(()=>ttsCount),0);
  await p.click('[data-mouth-pose="stop"]');await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);
  await p.close();
 }
 console.log('Silent simulator: visemes, concentric frames, downward yawn, bounds and reduced motion OK');
}finally{await b.close();}

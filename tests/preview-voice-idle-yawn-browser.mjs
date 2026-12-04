import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
const near=(a,b,t=.25)=>assert(Math.abs(a-b)<t,`${a} != ${b}`);
try{
 const p=await b.newPage();await p.setViewport({width:1100,height:1050});
 await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'no-preference'}]);
 await p.evaluateOnNewDocument(()=>{
  const st=window.setTimeout.bind(window),ct=window.clearTimeout.bind(window);let n=-1;window.idleTasks=new Map();
  window.setTimeout=(fn,ms,...args)=>{if(ms===10000 || ms===8200){const id=n--;idleTasks.set(id,{fn,ms,args});return id;}return st(fn,ms,...args);};
  window.clearTimeout=id=>{if(id<0)idleTasks.delete(id);else ct(id);};
  window.SpeechRecognition=class{constructor(){window.rec=this;}start(){}abort(){}};
  Object.defineProperty(window,'speechSynthesis',{value:{getVoices(){return []},cancel(){}}});
 });
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4182/');await p.evaluate(()=>document.querySelector('#appVoiceFab').click());
 await p.waitForSelector('#voiceReview.text-surface-open');await p.waitForFunction(()=>!document.querySelector('#voiceReviewMouth').classList.contains('is-greeting'));
 const timers=()=>p.evaluate(()=>[...idleTasks.entries()].map(([id,t])=>({id,ms:t.ms})));
 let initial=await timers();assert.equal(initial.length,1);assert.equal(initial[0].ms,10000);
 // Keyboard activity restarts the full idle delay rather than stacking timers.
 await p.keyboard.press('Shift');let afterKey=await timers();assert.equal(afterKey.length,1);assert.equal(afterKey[0].ms,10000);assert.notEqual(initial[0].id,afterKey[0].id);
 // Speech in progress suppresses the clock; ending it starts a fresh full interval.
 await p.evaluate(()=>rec.onspeechstart());assert.equal((await timers()).length,0);
 await p.evaluate(()=>rec.onspeechend());assert.equal((await timers())[0].ms,10000);
 // A held pointer cannot start an idle yawn; releasing starts a fresh interval.
 await p.evaluate(()=>document.dispatchEvent(new PointerEvent('pointerdown',{pointerId:22,bubbles:true})));
 assert.equal((await timers()).length,0);
 await p.evaluate(()=>document.dispatchEvent(new PointerEvent('pointerup',{pointerId:22,bubbles:true})));
 assert.equal((await timers())[0].ms,10000);
 const runTimer=()=>p.evaluate(()=>{const [id,task]=idleTasks.entries().next().value;idleTasks.delete(id);task.fn(...task.args);});
 await runTimer();
 const stages=await p.evaluate(()=>{
  const mouth=document.querySelector('#voiceReviewMouth'),inner=document.querySelector('#voiceReviewMouth .voice-mouth-inner'),a=mouth.getAnimations().find(x=>x.constructor.name==='Animation');a.pause();
  return [0,180,450,756,1080,1350,1620,1799].map(t=>{a.currentTime=t;const r=e=>e.getBoundingClientRect().toJSON();return {outer:r(mouth),inner:r(inner)};});
 });
 for(const g of stages){near(g.outer.top,stages[0].outer.top);near(g.inner.top,stages[0].inner.top);near(g.outer.left+g.outer.width/2,stages[0].outer.left+stages[0].outer.width/2);}
 near(stages[2].inner.width,stages[2].inner.height,.1);assert(stages[3].inner.width>stages[2].inner.width);assert(stages[3].inner.height>stages[5].inner.height);
 near(stages[3].outer.width,stages[4].outer.width);near(stages[3].outer.height,stages[4].outer.height);
 near(stages[2].outer.width,stages[5].outer.width);near(stages[2].outer.height,stages[5].outer.height);
 near(stages[1].outer.width,stages[6].outer.width);near(stages[1].outer.height,stages[6].outer.height);
 near(stages[0].outer.width,stages[7].outer.width,.5);near(stages[0].outer.height,stages[7].outer.height,.5);
 // Compact mouth slot inside the restored eye frame, with the idle lip shape.
 const dims=await p.evaluate(()=>{const no=document.querySelector('#voiceCancel').getBoundingClientRect(),screen=document.querySelector('.screen').getBoundingClientRect(),slotW=no.width*.46,slotH=no.width*.24;return {slotW,slotH,gap:Math.min(screen.width*2.5/70.66972,Math.min(slotW,slotH)/3)};});
 near(stages[0].outer.width,Math.min(dims.slotW,dims.slotW*.68+2*dims.gap),1);
 near(stages[0].outer.height,Math.min(dims.slotH,dims.slotH*.32+2*dims.gap),1);
 await p.evaluate(()=>document.querySelector('#voiceReviewMouth').getAnimations().find(x=>x.constructor.name==='Animation').finish());
 await p.waitForFunction(()=>document.querySelector('#voiceReview').classList.contains('yawn-eyes') && document.querySelector('#voiceCancel span').getAnimations().some(a=>a.constructor.name==='Animation'));
 const blinks=await p.evaluate(()=>{
  const icons=[...document.querySelectorAll('#voiceReview button span')],anims=icons.map(e=>e.getAnimations().find(a=>a.constructor.name==='Animation'));
  anims.forEach(a=>a.pause());return [0,120,240,360,480,600,720].map(t=>{anims.forEach(a=>a.currentTime=t);return icons.map(e=>e.getBoundingClientRect().height);});
 });
 for(let eye=0;eye<2;eye++){for(const t of [1,3,5])assert(blinks[t][eye]<blinks[0][eye]*.14);for(const t of [2,4,6])near(blinks[t][eye],blinks[0][eye]);}
 assert.equal((await timers())[0].ms,8200,'starts are ten seconds apart');
 // Activity cancels triple blink and restarts a full idle interval.
 await p.keyboard.press('Shift');assert.equal((await timers())[0].ms,10000);
 assert.equal(await p.$eval('#voiceReview',e=>e.classList.contains('yawn-eyes')),false);
 // Activity during a yawn aborts it, without post-yawn blinking.
 await runTimer();await p.keyboard.press('Shift');assert.equal((await timers())[0].ms,10000);
 assert.equal(await p.$eval('#voiceReview',e=>e.classList.contains('yawn-eyes')),false);
 assert.equal(await p.$eval('#voiceReviewMouth',e=>e.getAnimations().some(a=>a.constructor.name==='Animation')),false);
 // A visible transcript is not itself a continuing interaction; typing resets the timer.
 await p.$eval('#voiceTranscript',e=>{e.value='ketik contoh';e.dispatchEvent(new Event('input',{bubbles:true}));});
 assert.equal((await timers())[0].ms,10000);
 await p.$eval('#voiceReviewMouth',e=>e.dataset.curve='smile');await runTimer();
 const curve=await p.$eval('#voiceReviewMouth',e=>({outer:getComputedStyle(e).clipPath,inner:getComputedStyle(e.firstElementChild).clipPath}));
 assert.equal(curve.outer,'none');assert.equal(curve.inner,'none');
 assert.equal(await p.$eval('#voiceReviewMouth',e=>e.getAnimations().some(a=>a.constructor.name==='Animation')),true);
 await p.keyboard.press('Shift');
 assert.match(await p.$eval('#voiceReviewMouth',e=>getComputedStyle(e).clipPath),/voice-mouth-smile/);assert.equal((await timers())[0].ms,10000);
 await p.click('#voiceCancel');assert.equal((await timers()).length,0);
 await p.close();
 // Reduced motion suppresses both the idle timer and the blink animation.
 const reduced=await b.newPage();await reduced.setViewport({width:1100,height:1050});await reduced.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await reduced.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4182/');await reduced.click('#mouthSimulator summary');await reduced.click('[data-mouth-pose="yawn"]');
 assert.equal(await reduced.$eval('#voiceReview',e=>e.getAnimations({subtree:true}).length),0);await reduced.close();
 console.log('10s idle reset, U-O-A-O-U, exactly three blinks, interaction cancellation and reduced motion OK');
}finally{await b.close();}

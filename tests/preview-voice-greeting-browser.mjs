import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {
 const p=await b.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'no-preference'}]);
 await p.evaluateOnNewDocument(()=>{
  window.recognizers=[];window.SpeechRecognition=class{constructor(){recognizers.push(this)}start(){}abort(){this.aborted=true}};
  window.SpeechSynthesisUtterance=class{constructor(text){this.text=text}};
  window.fakeSynth={voices:[{lang:'id-ID',localService:true}],getVoices(){return this.voices},speak(u){this.utterance=u},cancel(){this.cancelled=true}};
  Object.defineProperty(window,'speechSynthesis',{value:window.fakeSynth});
 });
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4182/');await p.evaluate(()=>{localStorage.removeItem('gt30-voice-output');document.querySelector('#appVoiceFab').click()});
 assert(await p.$eval('#settingsVoiceOutput',e=>e.checked));assert.equal(await p.evaluate(()=>fakeSynth.utterance.text),'pripun ndoro');assert.equal(await p.evaluate(()=>recognizers.length),0,'recognition must wait for greeting');
 await p.evaluate(()=>fakeSynth.utterance.onstart());assert(await p.$eval('#voiceReviewMouth',e=>e.classList.contains('is-speaking')));
 await p.evaluate(()=>fakeSynth.utterance.onboundary({charIndex:3}));await new Promise(r=>setTimeout(r,150));assert(await p.$eval('#voiceReviewMouth',e=>!!e.style.width && !!e.style.getPropertyValue('--mouth-inset')));
 await p.evaluate(()=>fakeSynth.utterance.onend());assert.equal(await p.evaluate(()=>recognizers.length),1);assert(!(await p.$eval('#voiceReviewMouth',e=>e.classList.contains('is-speaking'))));
 await p.evaluate(()=>document.querySelector('#voiceCancel').click());await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);
 await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.evaluate(()=>{document.querySelector('#settingsVoiceOutput').checked=false;document.querySelector('#settingsVoiceOutput').dispatchEvent(new Event('change'));document.querySelector('#appVoiceFab').click()});
 assert(await p.$eval('#voiceMouthGreeting',e=>!e.hidden && e.textContent==='pripun ndoro'));assert.equal(await p.evaluate(()=>recognizers.length),2);
 const sizes=await p.evaluate(()=>{let r=e=>e.getBoundingClientRect().toJSON();return {m:r(document.querySelector('#voiceReviewMouth')),i:r(document.querySelector('.voice-mouth-inner')),eye:r(document.querySelector('#voiceReviewFrame'))}});
 assert(sizes.i.width<=sizes.m.width && sizes.m.width<=sizes.eye.width+1);
 await p.evaluate(()=>document.querySelector('#voiceCancel').click());assert(await p.$eval('#voiceMouthGreeting',e=>e.hidden));
 await p.reload();assert.equal(await p.$eval('#settingsVoiceOutput',e=>e.checked),false);
 await p.evaluate(()=>document.querySelector('#simulateFaceReply').click());assert.match(await p.$eval('#voiceTranscript',e=>e.value),/contoh jawaban/);assert.match(await p.$eval('#voicePreviewStatus',e=>e.textContent),/bukan hasil model/);assert.equal(await p.evaluate(()=>recognizers.length),0);
 await p.focus('#voiceTranscript');assert(await p.$eval('#voiceMouthEditor',e=>!e.hidden && document.activeElement===e));await p.type('#voiceMouthEditor','Apa kabar?');await p.evaluate(()=>document.querySelector('#voiceApprove').click());assert.match(await p.$eval('#voicePreviewStatus',e=>e.textContent),/tidak diproses/);await p.close();
 console.log('Greeting preference, offline-voice gating, speech animation, cancellation and simulated chat face OK');
}finally{await b.close();}

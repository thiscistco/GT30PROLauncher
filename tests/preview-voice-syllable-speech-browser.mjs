import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try{
 const p=await b.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'no-preference'}]);
 await p.evaluateOnNewDocument(()=>{
  window.SpeechRecognition=class{start(){}abort(){}};window.SpeechSynthesisUtterance=class{constructor(text){this.text=text}};
  window.fakeSynth={getVoices(){return [{lang:'id-ID',localService:true}]},speak(u){this.utterance=u},cancel(){}};
  Object.defineProperty(window,'speechSynthesis',{value:window.fakeSynth});
  const si=window.setInterval.bind(window),ci=window.clearInterval.bind(window);
  window.setInterval=(fn,ms)=>{if(ms===100){window.syllableTick=fn;return -44;}return si(fn,ms);};
  window.clearInterval=id=>{if(id===-44){window.syllableTick=null;return;}ci(id);};
 });
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4182/');await p.evaluate(()=>{localStorage.removeItem('gt30-voice-output');document.querySelector('#appVoiceFab').click();});
 await p.waitForSelector('#voiceReview.text-surface-open');assert.equal(await p.evaluate(()=>fakeSynth.utterance.text),'pripun ndoro');
 await p.evaluate(()=>{fakeSynth.utterance.onstart();fakeSynth.utterance.onboundary({charIndex:0,charLength:6});});
 const shape=()=>p.$eval('.voice-mouth-inner',e=>{const r=e.getBoundingClientRect();return {w:r.width,h:r.height,top:r.top};});
 let pri=await shape();await p.evaluate(()=>syllableTick());let priPartial=await shape();await p.evaluate(()=>syllableTick());let pun=await shape();
 assert(priPartial.h<pri.h,'one pulse within pri');assert(pri.w>pun.w,'pun moves to U, not per-letter P');
 await p.evaluate(()=>syllableTick());await p.evaluate(()=>syllableTick());let held=await shape();await p.evaluate(()=>syllableTick());let heldAgain=await shape();
 assert(Math.abs(held.w-heldAgain.w)<.1 && Math.abs(held.h-heldAgain.h)<.1,'do not run into next word before boundary');
 await p.evaluate(()=>fakeSynth.utterance.onboundary({charIndex:7,charLength:5}));let ndo=await shape();assert(Math.abs(ndo.w-ndo.h)<.1,'ndo uses O syllable, circular');
 await p.evaluate(()=>fakeSynth.utterance.onend());assert.equal(await p.evaluate(()=>syllableTick),null);assert.equal(await p.$eval('#voiceReviewMouth',e=>e.classList.contains('is-speaking')),false);
 await p.click('#voiceCancel');await p.close();console.log('Speech follows syllables, pulses within words, honors TTS ranges and stops cleanly');
}finally{await b.close();}

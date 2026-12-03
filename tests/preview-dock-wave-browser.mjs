import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {for(const theme of ['light','dark'])for(const reduced of [false,true]) {
 const p=await b.newPage();await p.setViewport({width:1100,height:950});if(reduced)await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.evaluateOnNewDocument(()=>{window.meterRequests=0;window.mockRecognizers=[];window.SpeechRecognition=class{constructor(){mockRecognizers.push(this)}start(){}abort(){this.aborted=true}stop(){}};Object.defineProperty(navigator,'mediaDevices',{value:{getUserMedia:()=>{window.meterRequests++;return Promise.reject(new Error('unexpected meter'));}}});});
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});await p.click('#tabSuper');await p.evaluate(t=>document.querySelector('#superPage').dataset.theme=t,theme);
 await p.click('#appVoiceFab');await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);await p.waitForFunction(()=>document.querySelector('#voiceReview').getAnimations().length===0);
 assert.equal(await p.$('.voice-review-wave'),null);assert.equal(await p.evaluate(()=>meterRequests),0);
 assert.equal(await p.$eval('#superDock',e=>getComputedStyle(e).visibility),'visible');
 const state=await p.evaluate(()=>{let y=getComputedStyle(document.querySelector('#voiceApprove')),n=getComputedStyle(document.querySelector('#voiceCancel'));return {yes:y.color,no:n.color,yesBg:y.backgroundColor,noBg:n.backgroundColor}});
 assert.notEqual(state.yes,state.no);await p.click('#voiceCancel');await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);assert(await p.evaluate(()=>mockRecognizers.at(-1).aborted));await p.close();
}console.log('Dock stays visible; two-control voice review does not request an extra meter microphone');}finally{await b.close()}

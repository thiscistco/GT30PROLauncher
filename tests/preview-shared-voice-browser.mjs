import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {for(const theme of ['light','dark'])for(const reduced of [false,true])for(const mode of ['super','drawer']) {
 const p=await b.newPage();await p.setViewport({width:1280,height:1000});if(reduced)await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.evaluateOnNewDocument(()=>{window.instances=[];window.SpeechRecognition=class{constructor(){instances.push(this)}start(){}abort(){this.aborted=true}result(text){this.onresult({resultIndex:0,results:[Object.assign([{transcript:text}],{isFinal:true})]})}}});
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});await p.click('#tabSuper');await p.evaluate(t=>document.querySelector('#superPage').dataset.theme=t,theme);
 if(mode==='drawer'){const f=await(await p.$('#superSharedFrame')).contentFrame();await f.evaluate(()=>document.querySelector('#openAppDrawer').click());await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);}
 await p.$eval('#appVoiceFab',e=>e.scrollIntoView({block:'center'}));await p.click('#appVoiceFab');await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);
 const a=await p.evaluate(()=>({placeholder:document.querySelector('#voiceTranscript').placeholder,font:getComputedStyle(document.querySelector('#voiceTranscript')).fontFamily,wave:getComputedStyle(document.querySelector('.voice-review-wave')).backgroundColor,animations:document.querySelector('#voiceReview').getAnimations().length}));
 assert.equal(a.placeholder,'Berikan Perintah');assert.match(a.font,/Nunito/);assert.equal(a.wave,'rgba(0, 0, 0, 0)');if(reduced)assert.equal(a.animations,0);
 if(!reduced)await p.waitForFunction(()=>document.querySelector('#voiceReview').getAnimations().length===0);
 await p.evaluate(()=>instances.at(-1).result('yo buka jam'));await p.click('#voiceCancel');await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);assert(await p.evaluate(()=>instances.at(-1).aborted));assert(await p.$eval('#clockPage',e=>e.hidden));await p.close();
 } console.log('Shared review themes, motion preference, cancellation and microphone cleanup OK');
}finally{await b.close()}

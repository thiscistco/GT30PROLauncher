import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {
 const p=await b.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.evaluateOnNewDocument(()=>{window.mics=[];window.SpeechRecognition=class{constructor(){mics.push(this)}start(){}abort(){this.aborted=true}result(t){this.onresult({resultIndex:0,results:[Object.assign([{transcript:t}],{isFinal:true})]});}};});
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4183/');
 await p.evaluate(()=>document.querySelector('#appVoiceFab').click());
 assert.equal(await p.$('#voiceMouthEditor'),null,'manual mouth editor is removed');
 assert.equal(await p.$eval('#voiceTranscript',e=>e.readOnly),true,'recognized text is not manually editable');
 await p.evaluate(()=>mics[0].result('ketik buka kalender'));
 assert.equal(await p.$eval('#voiceTranscript',e=>e.value),'ketik buka kalender');
 assert.equal(await p.$('#voiceMouthInputPreview'),null,'recognized text is no longer duplicated inside the mouth');
 await p.evaluate(()=>document.querySelector('#voiceApprove').click());
 assert.match(await p.$eval('#voicePreviewStatus',e=>e.textContent),/Perintah tidak dikenal/);assert(await p.$eval('#calendarPage',e=>e.hidden));
 await p.evaluate(()=>document.querySelector('#voiceCancel').click());
 await p.evaluate(()=>document.querySelector('#appVoiceFab').click());await p.evaluate(()=>mics[1].result('yo buka kalender'));
 await p.evaluate(()=>document.querySelector('#voiceApprove').click());assert(!(await p.$eval('#calendarPage',e=>e.hidden)));
 await p.close();console.log('Voice button is trigger-free and command-only; manual editor and typing/chat routes are absent');
}finally{await b.close();}

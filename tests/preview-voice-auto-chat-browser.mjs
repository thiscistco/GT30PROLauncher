import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {
 const p=await b.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.evaluateOnNewDocument(()=>{window.recognizers=[];window.SpeechRecognition=class{constructor(){recognizers.push(this)}start(){}abort(){}result(t,fin=true){this.onresult({resultIndex:0,results:[Object.assign([{transcript:t}],{isFinal:fin})]});}};});
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4183/');
 await p.evaluate(()=>{document.querySelector('#settingsVoiceOutput').checked=false;document.querySelector('#appVoiceFab').click()});
 let initial=await p.$eval('#voiceTranscript',e=>e.getBoundingClientRect().toJSON());
 await p.evaluate(()=>recognizers.at(-1).result('ketik '+ 'rapat sekolah '.repeat(80)));
 let grow=await p.evaluate(()=>{let box=document.querySelector('#voiceTranscript'),text=document.querySelector('#voiceMouthInputPreview'),mouth=document.querySelector('#voiceReviewMouth'),screen=document.querySelector('.screen');return {box:box.getBoundingClientRect().toJSON(),mouth:mouth.getBoundingClientRect().toJSON(),screen:screen.getBoundingClientRect().toJSON(),height:text.clientHeight,scrollHeight:text.scrollHeight,overflow:getComputedStyle(text).overflowY};});
 assert(grow.box.height>initial.height && grow.box.top<initial.top);assert(grow.box.top>=grow.screen.top-1 && grow.box.bottom<=grow.screen.bottom+1);assert(grow.mouth.bottom<=grow.box.bottom+1);assert(grow.scrollHeight>grow.height && grow.overflow==='auto');
 await p.evaluate(()=>document.querySelector('#voiceCancel').click());await p.evaluate(()=>document.querySelector('#appVoiceFab').click());
 await p.evaluate(()=>recognizers.at(-1).result('ketik rapat sekolah'));
 assert.equal(await p.$eval('#voiceMouthInputPreview',e=>e.textContent),'rapat sekolah');
 assert.match(await p.$eval('#voicePreviewStatus',e=>e.textContent),/5 detik/);
 await p.evaluate(()=>recognizers.at(-1).result('batal'));assert(await p.$eval('#voiceReview',e=>e.hidden));
 await p.evaluate(()=>document.querySelector('#appVoiceFab').click());await p.evaluate(()=>recognizers.at(-1).result('bagaimana kabar?'));await p.evaluate(()=>recognizers.at(-1).result('setuju'));
 assert.match(await p.$eval('#voicePreviewStatus',e=>e.textContent),/Chat lokal belum tersedia/);
 await p.evaluate(()=>document.querySelector('#voiceCancel').click());
 await p.evaluate(()=>document.querySelector('#appVoiceFab').click());await p.evaluate(()=>recognizers.at(-1).result('yo buka kalender'));
 await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden,{timeout:8000});
 await p.evaluate(()=>document.querySelector('#simulateFaceReply').click());
 let m=await p.evaluate(()=>{let r=s=>document.querySelector(s).getBoundingClientRect().toJSON();let text=document.querySelector('#voiceMouthInputPreview');return {inner:r('.voice-mouth-inner'),preview:r('#voiceMouthInputPreview'),hidden:text.hidden,text:text.textContent,color:getComputedStyle(text).color};});
 assert(!m.hidden && m.text.includes('contoh jawaban'));assert.equal(m.color,'rgb(231, 107, 114)');assert(m.preview.left>=m.inner.left-.5 && m.preview.right<=m.inner.right+.5);
 await p.close();console.log('Voice auto, spoken cancellation/approval, trigger removal, chat fallback and reply in mouth OK');
} finally {await b.close();}

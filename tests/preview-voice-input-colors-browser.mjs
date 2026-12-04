import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {
 for(const theme of ['light','dark'])for(const size of ['small','medium','large']){
  const p=await browser.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.evaluateOnNewDocument(()=>{window.voices=[];window.SpeechRecognition=class{constructor(){voices.push(this)}start(){}abort(){} result(t){this.onresult({resultIndex:0,results:[Object.assign([{transcript:t}],{isFinal:true})]});}};});
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4182/');
  await p.evaluate(({theme,size})=>{document.querySelector('#superPage').dataset.theme=theme;document.querySelector('.screen').dataset.buttonSize=size;document.querySelector('#settingsVoiceOutput').checked=false;document.querySelector('#appVoiceFab').click();},{theme,size});
  const eyeColors=await p.evaluate(()=>[getComputedStyle(document.querySelector('#voiceCancel')).color,getComputedStyle(document.querySelector('#voiceApprove')).color]);
  assert(await p.$eval('#voiceMouthGreeting',e=>e.hidden && !e.textContent),'no greeting label');
  await p.evaluate(()=>voices[0].result('ketik ini masukan pengguna'));
  const recognized=await p.evaluate(()=>{const r=s=>document.querySelector(s).getBoundingClientRect().toJSON(),preview=document.querySelector('#voiceMouthInputPreview');return {hidden:preview.hidden,text:preview.textContent,color:getComputedStyle(preview).color,outerColor:getComputedStyle(document.querySelector('#voiceTranscript')).color,preview:r('#voiceMouthInputPreview'),inner:r('.voice-mouth-inner'),surface:document.querySelector('#voiceTranscript').value};});
  assert(!recognized.hidden);assert.equal(recognized.text,'ini masukan pengguna');assert.equal(recognized.surface,'ketik ini masukan pengguna');assert.equal(recognized.color,'rgb(255, 255, 255)');assert.equal(recognized.outerColor,'rgba(0, 0, 0, 0)');
  for(const side of ['left','top'])assert(recognized.preview[side]>=recognized.inner[side]-.5);for(const side of ['right','bottom'])assert(recognized.preview[side]<=recognized.inner[side]+.5);
  await p.focus('#voiceTranscript');await p.waitForFunction(()=>!document.querySelector('#voiceMouthEditor').hidden);
  const edit=await p.evaluate(()=>{const e=document.querySelector('#voiceMouthEditor'),r=s=>document.querySelector(s).getBoundingClientRect().toJSON();return {color:getComputedStyle(e).color,caret:getComputedStyle(e).caretColor,editor:r('#voiceMouthEditor'),inner:r('.voice-mouth-inner'),previewHidden:document.querySelector('#voiceMouthInputPreview').hidden};});
  assert.equal(edit.color,'rgb(255, 255, 255)');assert.equal(await p.$eval('#voiceMouthEditor',e=>getComputedStyle(e).fontWeight),'700');assert.equal(edit.caret,'rgb(255, 255, 255)');assert(edit.previewHidden);
  for(const side of ['left','top'])assert(edit.editor[side]>=edit.inner[side]-.5);for(const side of ['right','bottom'])assert(edit.editor[side]<=edit.inner[side]+.5);
  await p.click('#voiceCancel');await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);
  await p.evaluate(()=>document.querySelector('#simulateFaceReply').click());
  assert.equal(await p.$eval('#voiceTranscript',e=>getComputedStyle(e).color),'rgba(0, 0, 0, 0)','outer panel text is transparent while reply shows in mouth');assert.equal(await p.$eval('#voiceTranscript',e=>getComputedStyle(e).fontWeight),'700');
  assert.equal(await p.$eval('#voiceMouthInputPreview',e=>e.hidden),false,'reply is shown in mouth');assert.equal(await p.$eval('#voiceMouthInputPreview',e=>getComputedStyle(e).color),'rgb(231, 107, 114)','reply in mouth uses red');assert.match(await p.$eval('#voiceMouthInputPreview',e=>e.textContent),/contoh jawaban/);
  await p.focus('#voiceTranscript');await p.type('#voiceMouthEditor','Pertanyaan baru');assert.equal(await p.$eval('#voiceMouthEditor',e=>getComputedStyle(e).color),'rgb(255, 255, 255)');
  await p.evaluate(()=>document.querySelector('#voiceCancel').click());await p.close();
 }
 console.log('Dictated and typed input inside black frame uses bold white; replies use red; greeting is not shown');
}finally{await browser.close();}

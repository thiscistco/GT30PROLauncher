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
  await p.evaluate(()=>voices[0].result('buka kalender'));
  const recognized=await p.evaluate(()=>{const box=document.querySelector('#voiceTranscript');return {color:getComputedStyle(box).color,surface:box.value};});
  assert.equal(recognized.surface,'buka kalender');assert.equal(recognized.color,'rgb(255, 255, 255)');
  assert.equal(await p.$('#voiceMouthInputPreview'),null,'recognized text is no longer duplicated inside the mouth');
  assert.equal(await p.$('#voiceMouthEditor'),null,'manual editor stays removed');
  await p.click('#voiceCancel');await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);
  await p.evaluate(()=>document.querySelector('#simulateFaceReply').click());
  assert.equal(await p.$eval('#voiceTranscript',e=>getComputedStyle(e).color),theme==='dark'?'rgb(240, 160, 164)':'rgb(224, 128, 132)','reply uses red inside the black mouth');assert.equal(await p.$eval('#voiceTranscript',e=>getComputedStyle(e).fontWeight),'700');
  assert.match(await p.$eval('#voiceTranscript',e=>e.value),/contoh jawaban/);
  await p.evaluate(()=>document.querySelector('#voiceCancel').click());await p.close();
 }
 console.log('Recognized commands and replies stay readable inside the black mouth; greeting is not shown');
}finally{await browser.close();}

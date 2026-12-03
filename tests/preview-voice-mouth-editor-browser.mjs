import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {
 for(const edge of ['left','right','top','bottom']) for(const theme of ['light','dark']) {
  const p=await browser.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4182/');
  await p.evaluate(theme=>document.querySelector('#superPage').dataset.theme=theme,theme);
  await p.focus('#appVoiceFab');await p.keyboard.down('Alt');await p.keyboard.press(({left:'ArrowLeft',right:'ArrowRight',top:'ArrowUp',bottom:'ArrowDown'})[edge]);await p.keyboard.up('Alt');
  await p.evaluate(()=>document.querySelector('#appVoiceFab').click());
  await p.click('#voiceTranscript');
  assert(await p.$eval('#voiceMouthEditor',e=>document.activeElement===e && !e.hidden),'cursor goes into inner switch');
  const geom=()=>p.evaluate(()=>{const r=s=>document.querySelector(s).getBoundingClientRect().toJSON();const e=document.querySelector('#voiceMouthEditor'),screen=document.querySelector('.screen'),s=getComputedStyle(e);return {mouth:r('#voiceReviewMouth'),inner:r('.voice-mouth-inner'),editor:r('#voiceMouthEditor'),panel:r('#voiceTranscript'),eye:r('#voiceReviewFrame'),screen:r('.screen'),padding:[s.paddingTop,s.paddingRight,s.paddingBottom,s.paddingLeft].map(parseFloat),scale:screen.getBoundingClientRect().width/screen.offsetWidth};});
  assert.equal(await p.$eval('#voiceMouthEditor',e=>getComputedStyle(e).textAlign),'justify','input uses justified alignment');
  assert.equal(await p.$eval('#voiceTranscript',e=>getComputedStyle(e).textAlign),'center','reply alignment is unchanged');
  let before=await geom();for(const inset of before.padding)assert(Math.abs(inset*before.scale-before.screen.width/70.66972)<1,'1 mm input inset');await p.type('#voiceMouthEditor','Halo ndoro');assert.equal(await p.$eval('#voiceTranscript',e=>e.value),'Halo ndoro');
  await p.type('#voiceMouthEditor',' '+ 'kata '.repeat(40)+'\nbaris terakhir');const after=await geom();
  assert((await p.$eval('#voiceMouthEditor',e=>e.value)).endsWith('\nbaris terakhir'),'justification does not alter input or newlines');
  assert(after.mouth.width>before.mouth.width && after.mouth.height>=before.mouth.height);
  assert(after.editor.left>=after.inner.left-1 && after.editor.right<=after.inner.right+1);
  assert(after.mouth.width<=after.eye.width+1);
  assert(after.mouth.bottom<=after.panel.bottom-after.screen.width*5/70.66972+1);
  await p.evaluate(()=>document.querySelector('#voiceCancel').click());
  assert(await p.$eval('#voiceMouthEditor',e=>e.hidden && !e.value));await p.close();
 }
 // Editing freezes recognition and ignores a late recognition callback.
 {
  const p=await browser.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.evaluateOnNewDocument(()=>{window.mics=[];window.SpeechRecognition=class {constructor(){mics.push(this)} start(){} abort(){this.aborted=true} result(t){this.onresult({resultIndex:0,results:[Object.assign([{transcript:t}],{isFinal:true})]});}};});
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4182/');await p.evaluate(()=>document.querySelector('#appVoiceFab').click());
  await p.evaluate(()=>mics[0].result('ketik awal'));await p.focus('#voiceTranscript');
  assert(await p.evaluate(()=>mics[0].aborted));assert.equal(await p.$eval('#voiceMouthEditor',e=>e.value),'ketik awal');
  await p.keyboard.type(' akhir');await p.evaluate(()=>mics[0].result('hasil terlambat'));
  assert.equal(await p.$eval('#voiceMouthEditor',e=>e.value),'ketik awal akhir');
  assert.equal(await p.$eval('#voiceTranscript',e=>e.value),'ketik awal akhir');
  await p.evaluate(()=>document.querySelector('#voiceApprove').click());
  assert.match(await p.$eval('#voicePreviewStatus',e=>e.textContent),/disetujui/);await p.close();
 }
 // A focused destination keeps the original selection and requires explicit approval.
 {
  const p=await browser.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4182/');
  await p.evaluate(()=>{let e=document.createElement('input');e.id='mouthTestDestination';e.value='awal akhir';Object.assign(e.style,{position:'absolute',left:'20px',top:'20px',zIndex:'99'});document.querySelector('.screen').appendChild(e);e.focus();e.setSelectionRange(5,5);});
  await p.click('#appVoiceFab');await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);await p.focus('#voiceTranscript');await p.type('#voiceMouthEditor','teks ');
  assert.equal(await p.$eval('#mouthTestDestination',e=>e.value),'awal akhir');
  await p.evaluate(()=>document.querySelector('#voiceApprove').click());assert.equal(await p.$eval('#mouthTestDestination',e=>e.value),'awal teks akhir');
  await p.close();
 }
 console.log('Mouth editor focus, input, growth, bounds, recognition race and cleanup OK');
}finally{await browser.close();}

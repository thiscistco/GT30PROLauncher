import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
const geom=async p=>p.evaluate(()=>{let r=s=>document.querySelector(s).getBoundingClientRect().toJSON();return {box:r('#voiceTranscript'),mouth:r('#voiceReviewMouth'),editor:r('#voiceMouthEditor'),screen:r('.screen')};});
try {
 for(const edge of ['left','right','top','bottom'])for(const theme of ['light','dark']){
  const p=await b.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.evaluateOnNewDocument(()=>{window.mics=[];window.SpeechRecognition=class{constructor(){mics.push(this)}start(){}abort(){this.aborted=true}result(t){this.onresult({resultIndex:0,results:[Object.assign([{transcript:t}],{isFinal:true})]});}};});
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4182/');await p.evaluate(theme=>document.querySelector('#superPage').dataset.theme=theme,theme);
  await p.focus('#appVoiceFab');await p.keyboard.down('Alt');await p.keyboard.press(({left:'ArrowLeft',right:'ArrowRight',top:'ArrowUp',bottom:'ArrowDown'})[edge]);await p.keyboard.up('Alt');
  await p.evaluate(()=>document.querySelector('#appVoiceFab').click());await p.evaluate(()=>mics[0].result('yo buka kalender'));
  await p.focus('#voiceTranscript');await p.$eval('#voiceMouthEditor',e=>e.value='');await p.type('#voiceMouthEditor','ketik '+ 'contoh '.repeat(20));
  let before=await geom(p);let x=(before.box.left+before.box.right)/2,y=(before.mouth.bottom+before.box.bottom)/2;
  assert(y>before.mouth.bottom && y<before.box.bottom,'discard area exists');
  // A drag over the region must not discard the text.
  await p.mouse.move(x,y);await p.mouse.down();await p.mouse.move(x+20,y);await p.mouse.up();
  assert(await p.$eval('#voiceMouthEditor',e=>!e.hidden && e.value.includes('contoh')),'drag must not discard');
  await p.mouse.click(x,y);
  assert(await p.$eval('#voiceMouthEditor',e=>e.hidden && e.value===''),'tap discards editor');
  assert.equal(await p.$eval('#voiceTranscript',e=>e.value),'');assert(await p.$eval('#voiceReview',e=>!e.hidden));
  assert.equal(await p.$eval('#voiceReview',e=>e.dataset.expression),'neutral');assert(await p.evaluate(()=>mics[0].aborted));
  await p.evaluate(()=>mics[0].result('yo buka jam'));assert.equal(await p.$eval('#voiceTranscript',e=>e.value),'','late result ignored');
  const after=await geom(p);assert(after.mouth.width<before.mouth.width,'returns to idle');
  await p.evaluate(()=>document.querySelector('#voiceApprove').click());assert(await p.$eval('#clockPage',e=>e.hidden),'discarded command not executed');
  await p.evaluate(()=>document.querySelector('#voiceCancel').click());await p.close();
 }
 // Voice typing can be discarded before opening the manual editor.
 {
  const p=await b.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.evaluateOnNewDocument(()=>{window.mics=[];window.SpeechRecognition=class{constructor(){mics.push(this)}start(){}abort(){this.aborted=true}result(t){this.onresult({resultIndex:0,results:[Object.assign([{transcript:t}],{isFinal:true})]});}};});
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4182/');await p.evaluate(()=>document.querySelector('#appVoiceFab').click());
  await p.evaluate(()=>mics[0].result('ketik '+ 'kata '.repeat(30)));let g=await geom(p);
  await p.mouse.click((g.box.left+g.box.right)/2,(g.mouth.bottom+g.box.bottom)/2);
  assert.equal(await p.$eval('#voiceTranscript',e=>e.value),'');assert(await p.$eval('#voiceMouthEditor',e=>e.hidden));assert(await p.evaluate(()=>mics[0].aborted));
  await p.evaluate(()=>mics[0].result('ketik teks terlambat'));assert.equal(await p.$eval('#voiceTranscript',e=>e.value),'');await p.close();
 }
 // Chat follow-up cancellation returns to idle without submitting.
 {
  const p=await b.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4182/');await p.evaluate(()=>document.querySelector('#simulateFaceReply').click());await p.focus('#voiceTranscript');await p.type('#voiceMouthEditor','pertanyaan yang batal');
  let g=await geom(p);await p.mouse.click((g.box.left+g.box.right)/2,(g.mouth.bottom+g.box.bottom)/2);
  assert(await p.$eval('#voiceMouthEditor',e=>e.hidden));assert.equal(await p.$eval('#voiceTranscript',e=>e.value),'');assert(await p.$eval('#voiceReview',e=>!e.hidden));
  await p.focus('#voiceTranscript');await p.type('#voiceMouthEditor','lalu batal dengan Escape');await p.keyboard.press('Escape');
  assert(await p.$eval('#voiceMouthEditor',e=>e.hidden));assert.match(await p.$eval('#voicePreviewStatus',e=>e.textContent),/dibatalkan/);await p.close();
 }
 // Cancelling a replacement must not delete or insert into the original field.
 {
  const p=await b.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4182/');
  await p.evaluate(()=>{let e=document.createElement('input');e.id='discardDestination';e.value='tidak berubah';Object.assign(e.style,{position:'absolute',left:'20px',top:'20px',zIndex:'99'});document.querySelector('.screen').appendChild(e);e.focus();e.setSelectionRange(0,5);});
  await p.click('#appVoiceFab');await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);await p.focus('#voiceTranscript');await p.type('#voiceMouthEditor','perubahan');await p.keyboard.press('Escape');
  await p.evaluate(()=>document.querySelector('#voiceApprove').click());assert.equal(await p.$eval('#discardDestination',e=>e.value),'tidak berubah');await p.close();
 }
 console.log('Below-mouth tap discards input, not swipes; idle, chat, target and stale recognition safety OK');
}finally{await b.close();}

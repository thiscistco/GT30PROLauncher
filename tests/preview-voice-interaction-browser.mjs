import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const m=process.env.PUPPETEER_MODULE;const {default:puppeteer}=await import(m.startsWith('/')?pathToFileURL(m).href:m);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox'],headless:true});
try {
 const p=await b.newPage();await p.setViewport({width:1000,height:950});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.evaluateOnNewDocument(()=>{window.mics=[];window.SpeechRecognition=class{constructor(){mics.push(this)}start(){}abort(){}result(t){this.onresult({resultIndex:0,results:[Object.assign([{transcript:t}],{isFinal:true})]});}};});
 await p.goto(pathToFileURL(resolve('preview/index.html')).href);await p.click('#homeDate');
 const fab=await p.$('#appVoiceFab');await fab.click();await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);
 let state=await p.evaluate(()=>{let r=s=>document.querySelector(s).getBoundingClientRect();let box=r('#voiceTranscript'),screen=r('.screen'),panel=r('#voiceReview'),fab=r('#appVoiceFab');return {hidden:document.querySelector('#voiceReview').hidden,placeholder:document.querySelector('#voiceTranscript').placeholder,left:box.left-screen.left,rightGap:screen.right-fab.right,right:box.right,panel:panel.left,fab:fab.width,buttons:['#voiceApprove','#voiceCancel'].map(s=>{let e=document.querySelector(s),r=e.getBoundingClientRect();return [r.width,r.height,getComputedStyle(e).borderRadius]})}});
 assert.equal(state.hidden,false);assert.equal(state.placeholder,'');assert(state.left>=-.5);assert(state.right>state.panel);for(const a of state.buttons){assert(Math.abs(a[0]-state.fab)<.5);assert(Math.abs(a[0]-a[1])<.5);assert.equal(a[2],'50%');}
 const field=await p.$('#voiceTranscript');let before=await field.boundingBox();await p.evaluate(()=>mics[0].result('yo tambah acara rapat dengan guru dan kepala sekolah di ruang utama pada hari senin mendatang'));let after=await field.boundingBox();assert(after.height>before.height,'panel grows with long command');assert(after.y<before.y,'panel grows upward');let screenBox=await p.$eval('.screen',e=>e.getBoundingClientRect().toJSON());assert(after.y>=screenBox.top-1 && after.y+after.height<=screenBox.bottom+1,'grown panel stays in viewport');
 await p.click('#voiceCancel');assert(await p.$eval('#voiceReview',e=>e.hidden));assert.equal(await p.$eval('#voiceTranscript',e=>e.value),'');assert.match(await p.$eval('#voicePreviewStatus',e=>e.textContent),/tidak ada perintah/i);
 await fab.click();await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);await p.evaluate(()=>mics[1].result('ketik rapat'));await p.click('#voiceApprove');assert(!(await p.$eval('#voiceReview',e=>e.hidden)));assert.match(await p.$eval('#voicePreviewStatus',e=>e.textContent),/Perintah tidak dikenal/);await p.click('#voiceCancel');
 let r=await fab.boundingBox();await p.mouse.move(r.x+r.width/2,r.y+r.height/2);await p.mouse.down();await new Promise(r=>setTimeout(r,650));assert(!(await p.$eval('#voiceReview',e=>e.hidden)));await p.mouse.up();assert(!(await p.$eval('#voiceReview',e=>e.hidden)));await p.click('#voiceCancel');
 await fab.focus();await p.keyboard.press('Enter');assert(!(await p.$eval('#voiceReview',e=>e.hidden)));await p.click('#voiceCancel');
 await fab.click();await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);await p.evaluate(()=>document.getElementById('calendarBack').click());assert(await p.$eval('#voiceReview',e=>e.hidden));
 console.log('Voice preview: command-only circles, alignment, fixed-height text, approve/cancel, hold and navigation OK');
} finally {await b.close();}

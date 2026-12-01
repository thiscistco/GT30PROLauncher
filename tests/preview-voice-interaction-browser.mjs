import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const m=process.env.PUPPETEER_MODULE;const {default:puppeteer}=await import(m.startsWith('/')?pathToFileURL(m).href:m);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox'],headless:true});
try {
 const p=await b.newPage();await p.setViewport({width:1000,height:950});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.goto(pathToFileURL(resolve('preview/index.html')).href);await p.click('#tabSuper');await p.click('#openCalendarModule');
 const fab=await p.$('#appVoiceFab');await fab.click();
 let state=await p.evaluate(()=>{let r=s=>document.querySelector(s).getBoundingClientRect();let box=r('#voiceTranscript'),screen=r('.screen'),panel=r('#voiceReview'),fab=r('#appVoiceFab');return {hidden:document.querySelector('#voiceReview').hidden,placeholder:document.querySelector('#voiceTranscript').placeholder,left:box.left-screen.left,rightGap:screen.right-fab.right,right:box.right,panel:panel.left,fab:fab.width,buttons:['#voiceApprove','#voiceCancel'].map(s=>{let e=document.querySelector(s),r=e.getBoundingClientRect();return [r.width,r.height,getComputedStyle(e).borderRadius]})}});
 assert.equal(state.hidden,false);assert.equal(state.placeholder,'berikan perintah');assert(Math.abs(state.left-state.rightGap)<.5);assert(state.right<state.panel);for(const a of state.buttons){assert(Math.abs(a[0]-state.fab)<.5);assert(Math.abs(a[0]-a[1])<.5);assert.equal(a[2],'50%');}
 const field=await p.$('#voiceTranscript');let before=await field.boundingBox();await field.type('yo tambah acara rapat dengan guru dan kepala sekolah di ruang utama pada hari senin mendatang');let after=await field.boundingBox();assert(after.height>before.height);assert(Math.abs((before.y+before.height)-(after.y+after.height))<1);
 await p.click('#voiceCancel');assert(await p.$eval('#voiceReview',e=>e.hidden));assert.equal(await p.$eval('#voiceTranscript',e=>e.value),'');assert.match(await p.$eval('#voicePreviewStatus',e=>e.textContent),/tidak ada perintah/i);
 await fab.click();await field.type('ketik rapat');await p.click('#voiceApprove');assert(await p.$eval('#voiceReview',e=>e.hidden));assert.equal(await p.$eval('#voiceTranscript',e=>e.value),'');
 let r=await fab.boundingBox();await p.mouse.move(r.x+r.width/2,r.y+r.height/2);await p.mouse.down();await new Promise(r=>setTimeout(r,650));assert(!(await p.$eval('#voiceReview',e=>e.hidden)));await p.mouse.up();assert(!(await p.$eval('#voiceReview',e=>e.hidden)));await p.click('#voiceCancel');
 await fab.focus();await p.keyboard.press('Enter');assert(!(await p.$eval('#voiceReview',e=>e.hidden)));await p.click('#voiceCancel');
 await fab.click();await p.evaluate(()=>document.getElementById('calendarBack').click());assert(await p.$eval('#voiceReview',e=>e.hidden));
 console.log('Voice preview: circles, alignment, growing text, approve/cancel, hold and navigation OK');
} finally {await b.close();}

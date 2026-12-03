import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {for(const edge of ['bottom','top']) {
 const p=await browser.newPage();await p.setViewport({width:1200,height:1100});
 await p.evaluateOnNewDocument(()=>{window.instances=[];window.SpeechRecognition=class{constructor(){instances.push(this)}start(){}abort(){this.aborted=true;}}});
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});
 await p.focus('#appVoiceFab');await p.keyboard.down('Alt');await p.keyboard.press(edge==='top'?'ArrowUp':'ArrowDown');await p.keyboard.up('Alt');
 await p.$eval('#appVoiceFab',e=>e.scrollIntoView({block:'center'}));await p.click('#appVoiceFab');
 await p.waitForFunction(()=>document.querySelector('#voiceReview').classList.contains('text-surface-open'));
 await p.click('#voiceCancel');
 assert(await p.evaluate(()=>instances.at(-1).aborted),'microphone must stop immediately');
 const text=await p.evaluate(()=>{let t=document.querySelector('#voiceTranscript'),panel=document.querySelector('#voiceReview'),a=t.getAnimations()[0];a.pause();const width=n=>{a.currentTime=n;return t.getBoundingClientRect().width};let result={start:width(0),mid:width(110),end:width(220),panelHidden:panel.hidden,inert:panel.inert};a.finish();return result;});
 assert(text.start>text.mid && text.mid>text.end && text.end<.1,JSON.stringify(text));assert(!text.panelHidden && text.inert);
 await p.waitForFunction(()=>document.querySelector('#voiceTranscript').hidden);
 const voice=await p.evaluate(()=>{let panel=document.querySelector('#voiceReview'),yes=document.querySelector('#voiceApprove'),no=document.querySelector('#voiceCancel'),a=panel.getAnimations()[0],ya=yes.getAnimations()[0];a.pause();ya.pause();const sample=n=>{a.currentTime=n;ya.currentTime=n;return {clip:getComputedStyle(panel).clipPath,yes:yes.getBoundingClientRect().top,no:no.getBoundingClientRect().top}};let result={a:sample(0),b:sample(160),c:sample(320)};a.finish();ya.finish();return result;});
 assert.notEqual(voice.a.clip,voice.b.clip);assert.notEqual(voice.b.clip,voice.c.clip);
 if(edge==='bottom')assert(voice.a.yes<voice.b.yes && voice.b.yes<voice.c.yes);else assert(voice.a.yes>voice.b.yes && voice.b.yes>voice.c.yes);
 assert(Math.abs(voice.c.yes-voice.c.no)<1,JSON.stringify(voice));
 await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);assert(await p.$eval('#voiceTranscript',e=>e.hidden));await p.close();
}console.log('Cross immediately stops recognition, retracts text, then collapses voice panel in both directions');}finally{await browser.close();}

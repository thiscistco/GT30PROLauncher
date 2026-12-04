import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {for(const edge of ['left','right','top','bottom']) {
 const p=await browser.newPage();await p.setViewport({width:1200,height:1100});
 await p.evaluateOnNewDocument(()=>{window.instances=[];window.SpeechRecognition=class{constructor(){instances.push(this)}start(){}abort(){this.aborted=true;}}});
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/');await p.focus('#appVoiceFab');await p.keyboard.down('Alt');await p.keyboard.press(({left:'ArrowLeft',right:'ArrowRight',top:'ArrowUp',bottom:'ArrowDown'})[edge]);await p.keyboard.up('Alt');
 await p.evaluate(()=>document.querySelector('#appVoiceFab').click());await p.waitForFunction(()=>document.querySelector('#voiceReview').classList.contains('text-surface-open'));
 await p.evaluate(()=>document.querySelector('#voiceCancel').click());assert(await p.evaluate(()=>instances.at(-1).aborted));
 const text=await p.evaluate(()=>{let t=document.querySelector('#voiceTranscript'),panel=document.querySelector('#voiceReview'),a=t.getAnimations()[0];a.pause();const height=n=>{a.currentTime=n;return t.getBoundingClientRect().height};let r={start:height(0),mid:height(110),end:height(220),panelHidden:panel.hidden,inert:panel.inert};a.finish();return r;});
 assert(text.start>text.mid && text.mid>text.end && text.end<.1,JSON.stringify(text));assert(!text.panelHidden && text.inert);
 await p.waitForFunction(()=>document.querySelector('#voiceTranscript').hidden);
 const voice=await p.evaluate(()=>{let panel=document.querySelector('#voiceReview'),yes=document.querySelector('#voiceApprove'),no=document.querySelector('#voiceCancel'),frame=document.querySelector('#voiceReviewFrame'),a=panel.getAnimations()[0],ya=yes.getAnimations()[0],na=no.getAnimations()[0],fa=frame.getAnimations()[0];a.pause();ya.pause();na.pause();fa.pause();const sample=n=>{a.currentTime=ya.currentTime=na.currentTime=fa.currentTime=n;return {yes:yes.getBoundingClientRect().left,no:no.getBoundingClientRect().left,yesTop:yes.getBoundingClientRect().top,noTop:no.getBoundingClientRect().top,frame:frame.getBoundingClientRect().width,frameTop:frame.getBoundingClientRect().top}};let r={a:sample(0),b:sample(160),c:sample(320)};a.finish();ya.finish();na.finish();fa.finish();return r;});
 const moving=edge==='left'?'yes':'no';assert(Math.abs(voice.a[moving]-voice.b[moving])>.1 && Math.abs(voice.b[moving]-voice.c[moving])>.1,JSON.stringify(voice));assert(Math.abs(voice.c.yes-voice.c.no)<1,JSON.stringify(voice));assert(voice.a.frame>voice.b.frame && voice.b.frame>voice.c.frame,JSON.stringify(voice));
 for(const k of ['yesTop','noTop','frameTop'])assert(Math.abs(voice.a[k]-voice.b[k])<.1 && Math.abs(voice.b[k]-voice.c[k])<.1,JSON.stringify(voice));
 await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);assert(await p.$eval('#voiceTranscript',e=>e.hidden));await p.close();
}console.log('Cross stops recognition immediately; text retracts vertically before controls converge');}finally{await browser.close();}

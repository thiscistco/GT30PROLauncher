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
 const voice=await p.evaluate(()=>{let panel=document.querySelector('#voiceReview'),yes=document.querySelector('#voiceApprove'),no=document.querySelector('#voiceCancel'),frame=document.querySelector('#voiceReviewFrame'),a=panel.getAnimations()[0],ya=yes.getAnimations()[0],na=no.getAnimations()[0],fa=frame.getAnimations()[0];a.pause();ya.pause();na.pause();fa.pause();const sample=n=>{a.currentTime=ya.currentTime=na.currentTime=fa.currentTime=n;const r=e=>e.getBoundingClientRect();let y=r(yes),x=r(no),f=r(frame);return {yes:y.left,no:x.left,yesTop:y.top,noTop:x.top,yesRight:y.right,noRight:x.right,yesBottom:y.bottom,noBottom:x.bottom,yesWidth:y.width,frame:f.width,frameHeight:f.height,frameLeft:f.left,frameTop:f.top,frameRight:f.right,frameBottom:f.bottom,scale:document.querySelector('.screen').getBoundingClientRect().width/document.querySelector('.screen').offsetWidth};};let r={a:sample(0),b:sample(160),c:sample(320)};a.finish();ya.finish();na.finish();fa.finish();return r;});
 // Closing always returns both controls to the voice anchor. Green stays there;
 // red travels from its mirrored position, horizontally or vertically.
 assert(Math.hypot(voice.a.no-voice.b.no,voice.a.noTop-voice.b.noTop)>.1 && Math.hypot(voice.b.no-voice.c.no,voice.b.noTop-voice.c.noTop)>.1,JSON.stringify(voice));
 assert(Math.abs(voice.c.yes-voice.c.no)<1 && Math.abs(voice.c.yesTop-voice.c.noTop)<1,JSON.stringify(voice));
 for(const k of ['yes','yesTop'])assert(Math.abs(voice.a[k]-voice.b[k])<.1 && Math.abs(voice.b[k]-voice.c[k])<.1,JSON.stringify(voice));
 for(const s of [voice.a,voice.b,voice.c]){
  const inset=Math.round(Math.min(3,s.yesWidth/s.scale*.08))*s.scale;
  assert(Math.abs(s.frameLeft-(Math.min(s.no,s.yes)+inset))<1,JSON.stringify(s));
  assert(Math.abs(s.frameRight-(Math.max(s.noRight,s.yesRight)-inset))<1,JSON.stringify(s));
  assert(Math.abs(s.frameTop-(Math.min(s.noTop,s.yesTop)+inset))<1,JSON.stringify(s));
  assert(Math.abs(s.frameBottom-(Math.max(s.noBottom,s.yesBottom)-inset))<1,JSON.stringify(s));
 }
 if(edge==='left'||edge==='right')assert(voice.a.frame>voice.b.frame && voice.b.frame>voice.c.frame,JSON.stringify(voice));
 else assert(voice.a.frameHeight>voice.b.frameHeight && voice.b.frameHeight>voice.c.frameHeight,JSON.stringify(voice));
 await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);assert(await p.$eval('#voiceTranscript',e=>e.hidden));await p.close();
}console.log('Cross stops recognition immediately; text retracts vertically before both controls return to the voice anchor');}finally{await browser.close();}
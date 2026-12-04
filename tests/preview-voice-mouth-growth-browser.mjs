import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
const near=(a,b,t=1)=>assert(Math.abs(a-b)<=t,`${a} != ${b}`);
try {
 for(const edge of ['left','right','top','bottom'])for(const size of ['small','medium','large'])for(const theme of ['light','dark']){
  const p=await b.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/');
  await p.evaluate(({size,theme})=>{document.querySelector('.screen').dataset.buttonSize=size;document.querySelector('#superPage').dataset.theme=theme;},{size,theme});
  await p.focus('#appVoiceFab');await p.keyboard.down('Alt');await p.keyboard.press(({left:'ArrowLeft',right:'ArrowRight',top:'ArrowUp',bottom:'ArrowDown'})[edge]);await p.keyboard.up('Alt');
  await p.evaluate(()=>document.querySelector('#appVoiceFab').click());
  await p.waitForFunction(()=>!document.querySelector('#voiceReviewMouth').classList.contains('is-greeting'));
  const measure=async text=>p.evaluate(text=>{const box=document.querySelector('#voiceTranscript');box.value=text;box.dispatchEvent(new Event('input',{bubbles:true}));const r=s=>document.querySelector(s).getBoundingClientRect().toJSON();return {mouth:r('#voiceReviewMouth'),frame:r('#voiceReviewFrame'),text:r('#voiceTranscript'),screen:r('.screen'),inputVisible:!document.querySelector('#voiceMouthInputPreview').hidden,padding:parseFloat(getComputedStyle(box).paddingTop),line:parseFloat(getComputedStyle(box).lineHeight),scale:document.querySelector('.screen').getBoundingClientRect().width/document.querySelector('.screen').offsetWidth};},text);
  const initial=await measure(''),command=await measure('yo '+ 'perintah '.repeat(40)),small=await measure('ketik abc'),half=await measure('ketik '+ 'a'.repeat(75)),full=await measure('ketik '+ 'a'.repeat(250)),reset=await measure('');
  assert(command.mouth.width>initial.mouth.width,'command text also grows mouth');
  assert(small.mouth.width>initial.mouth.width,'any text opens mouth to full width');assert(Math.abs(full.mouth.width-small.mouth.width)<1,'full-width mouth does not grow further');
  assert(half.mouth.height>=small.mouth.height && full.mouth.height>=half.mouth.height);
  near(full.mouth.width,full.frame.width);assert(full.mouth.top>=full.screen.top-1 && full.mouth.bottom<=full.screen.bottom+1,'grown mouth stays in viewport');
  assert(full.mouth.bottom<=full.text.bottom-full.screen.width*5/70.66972+1);
  assert(full.text.top+full.padding*full.scale>=full.mouth.bottom-1);
  assert(full.inputVisible,'dictated input is displayed inside the mouth');
  near(reset.mouth.width,initial.mouth.width);near(reset.mouth.height,initial.mouth.height);
  await p.click('#voiceCancel');await p.close();
 }
 // Growth animates after the reveal, and rapid reversal settles at neutral.
 {
  const p=await b.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'no-preference'}]);
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/');await p.evaluate(()=>document.querySelector('#appVoiceFab').click());await p.waitForSelector('#voiceReview.text-surface-open');await p.waitForFunction(()=>!document.querySelector('#voiceReviewMouth').classList.contains('is-greeting'));await p.$eval('#voiceReviewMouth',e=>e.getAnimations().filter(a=>a.constructor.name==='CSSTransition').forEach(a=>a.finish()));
  const before=await p.$eval('#voiceReviewMouth',e=>e.getBoundingClientRect().width);
  await p.$eval('#voiceTranscript',e=>{e.value='ketik '+ 'kata '.repeat(40);e.dispatchEvent(new Event('input',{bubbles:true}));});
  const transitions=await p.$eval('#voiceReviewMouth',e=>e.getAnimations().filter(a=>a.constructor.name==='CSSTransition').map(a=>a.transitionProperty));
  assert(transitions.includes('width') && transitions.includes('height'));
  await p.$eval('#voiceReviewMouth',e=>e.getAnimations().filter(a=>a.constructor.name==='CSSTransition').forEach(a=>a.finish()));
  assert(await p.$eval('#voiceReviewMouth',e=>e.getBoundingClientRect().width)>before);
  await p.$eval('#voiceTranscript',e=>{e.value='';e.dispatchEvent(new Event('input',{bubbles:true}));});
  await p.$eval('#voiceReviewMouth',e=>e.getAnimations().filter(a=>a.constructor.name==='CSSTransition').forEach(a=>a.finish()));
  near(await p.$eval('#voiceReviewMouth',e=>e.getBoundingClientRect().width),before);
  await p.click('#voiceCancel');await p.close();
 }
 // Exercise recognized partial and final speech, not only the editable simulation.
 {
  const p=await b.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.evaluateOnNewDocument(()=>{window.recognizers=[];window.SpeechRecognition=class {constructor(){recognizers.push(this)}start(){}abort(){} result(text,final){this.onresult({resultIndex:0,results:[Object.assign([{transcript:text}],{isFinal:final})]});}};});
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/');await p.evaluate(()=>document.querySelector('#appVoiceFab').click());
  await p.waitForFunction(()=>!document.querySelector('#voiceReviewMouth').classList.contains('is-greeting'));
  const width=()=>p.$eval('#voiceReviewMouth',e=>e.getBoundingClientRect().width);let base=await width();
  await p.evaluate(()=>recognizers[0].result('ketik '+ 'kata '.repeat(30),false));assert(await width()>base);
  await p.evaluate(()=>recognizers[0].result('ketik '+ 'kata '.repeat(40),true));assert(await width()>base);
  await p.click('#voiceCancel');await p.close();
 }
 console.log('All text grows mouth within frame and keeps text readable; reset returns to idle');
}finally{await b.close();}

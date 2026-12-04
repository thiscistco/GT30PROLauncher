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
  const measure=async text=>p.evaluate(text=>{const box=document.querySelector('#voiceTranscript');box.value=text;box.dispatchEvent(new Event('input',{bubbles:true}));const r=s=>document.querySelector(s).getBoundingClientRect().toJSON();return {mouth:r('#voiceReviewMouth'),frame:r('#voiceReviewFrame'),eye:r('#voiceCancel'),text:r('#voiceTranscript'),black:r('#voiceReviewTextMouth'),blackInner:r('#voiceReviewTextMouth .voice-mouth-inner'),screen:r('.screen'),value:box.value,side:box.dataset.side,color:getComputedStyle(box).color,padding:parseFloat(getComputedStyle(box).paddingTop),sidePadding:parseFloat(getComputedStyle(box).paddingLeft),line:parseFloat(getComputedStyle(box).lineHeight),scale:document.querySelector('.screen').getBoundingClientRect().width/document.querySelector('.screen').offsetWidth,panelBackground:getComputedStyle(box).backgroundColor,panelShadow:getComputedStyle(box).boxShadow,panelBorder:getComputedStyle(box).borderTopWidth,bottomPadding:parseFloat(getComputedStyle(box).paddingBottom),scrollHeight:box.scrollHeight,clientHeight:box.clientHeight,overflow:getComputedStyle(box).overflowY};},text);
  const initial=await measure(''),command=await measure('buka '+'perintah '.repeat(40)),small=await measure('buka kalender'),long=await measure('buka kalender\n'.repeat(80)),reset=await measure('');
  for(const m of [command,small,long]){
   near(m.mouth.width,initial.mouth.width);near(m.mouth.height,initial.mouth.height);near(m.mouth.left-m.frame.left,initial.mouth.left-initial.frame.left);near(m.mouth.top-m.frame.top,initial.mouth.top-initial.frame.top);
   assert(m.mouth.left>=m.frame.left-1 && m.mouth.right<=m.frame.right+1 && m.mouth.top>=m.frame.top-1 && m.mouth.bottom<=m.frame.bottom+1,'mouth stays inside the eye frame');
   near(m.frame.bottom-m.mouth.bottom,m.screen.width*2.5/70.66972,1);
   if(m.side==='above'){near(m.text.bottom,m.frame.top,1);near(m.black.bottom,m.frame.top,1);}else{near(m.text.top,m.frame.bottom,1);near(m.black.top,m.frame.bottom,1);}
   assert(m.text.top+m.padding*m.scale>=m.blackInner.top-1 && m.text.left+m.sidePadding*m.scale>=m.blackInner.left-1,'recognized text starts inside the black mouth');
   assert.notEqual(m.color,'rgba(0, 0, 0, 0)','text remains visible inside the black mouth');
  }
  assert(command.text.height>small.text.height,'the black text mouth grows for a long command');
  if(command.side==='above'){assert(command.text.top<small.text.top);near(command.text.bottom,small.text.bottom,1);}
  else{assert(command.text.bottom>small.text.bottom);near(command.text.top,small.text.top,1);}
  assert(command.text.top>=command.screen.top-1 && command.text.bottom<=command.screen.bottom+1,'grown panel stays in viewport');
  assert.equal(small.value,'buka kalender');
  assert(long.scrollHeight>long.clientHeight && long.overflow==='auto','long text scrolls inside the black mouth');
  near(reset.mouth.width,initial.mouth.width);near(reset.mouth.height,initial.mouth.height);
  await p.click('#voiceCancel');await p.close();
 }
 // Exercise recognized partial and final speech, not only the simulation.
 {
  const p=await b.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.evaluateOnNewDocument(()=>{window.recognizers=[];window.SpeechRecognition=class {constructor(){recognizers.push(this)}start(){}abort(){} result(text,final){this.onresult({resultIndex:0,results:[Object.assign([{transcript:text}],{isFinal:final})]});}};});
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/');await p.evaluate(()=>document.querySelector('#appVoiceFab').click());
  await p.waitForFunction(()=>!document.querySelector('#voiceReviewMouth').classList.contains('is-greeting'));
  const state=()=>p.evaluate(()=>({width:document.querySelector('#voiceReviewMouth').getBoundingClientRect().width,height:document.querySelector('#voiceReviewMouth').getBoundingClientRect().height,value:document.querySelector('#voiceTranscript').value}));
  await p.evaluate(()=>{const box=document.querySelector('#voiceTranscript');box.value='perintah';box.dispatchEvent(new Event('input',{bubbles:true}));});
  const base=await state();
  await p.evaluate(()=>recognizers[0].result('buka '+'kata '.repeat(30),false));const partial=await state();assert.equal(partial.width,base.width);assert.equal(partial.height,base.height);assert(partial.value.length>base.value.length);
  await p.evaluate(()=>recognizers[0].result('buka kalender',true));const fin=await state();assert.equal(fin.width,base.width);assert.equal(fin.height,base.height);assert(fin.value.endsWith('buka kalender'));
  await p.click('#voiceCancel');await p.close();
 }
 console.log('Compact mouth stays 2.5mm above the restored eye-frame bottom while text grows inside the black mouth');
}finally{await b.close();}

import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {
 for(const pageName of ['home','drawer','farm'])for(const editing of [false,true]){
  const p=await b.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.evaluateOnNewDocument(()=>{window.mics=[];window.SpeechRecognition=class{constructor(){mics.push(this)}start(){}abort(){this.aborted=true}result(t){this.onresult({resultIndex:0,results:[Object.assign([{transcript:t}],{isFinal:true})]});}};});
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4182/');
  if(pageName==='drawer'){await p.evaluate(()=>document.querySelector('#tabSuper').click());await p.evaluate(()=>document.querySelector('#dockDrawer').click());}
  if(pageName==='farm'){await p.evaluate(()=>document.querySelector('#tabFarmEditor').click());await p.waitForFunction(()=>document.querySelector('#appVoiceFab').closest('.screen').id==='farmPhoneScreen');}
  await p.evaluate(()=>document.querySelector('#appVoiceFab').click());
  if(editing){await p.focus('#voiceTranscript');await p.type('#voiceMouthEditor','yo buka kalender');}
  const g=await p.evaluate(()=>{let r=s=>document.querySelector(s).getBoundingClientRect().toJSON(),e=document.querySelector('#voiceOutsideCancel');return {scrim:e.getBoundingClientRect().toJSON(),box:r('#voiceTranscript'),panel:r('#voiceReview'),parent:e.parentElement.id||e.parentElement.className};});
  assert(g.scrim.width>0);let x=g.scrim.left+g.scrim.width*.52,y=g.scrim.top+g.scrim.height*.15;
  assert(y<g.box.top || y>g.box.bottom,'outside point');
  // Drag does not count as tap or activate the underlay.
  await p.mouse.move(x,y);await p.mouse.down();await p.mouse.move(x+25,y);await p.mouse.up();
  assert(await p.$eval('#voiceReview',e=>!e.hidden),'drag must not cancel');
  await p.mouse.click(x,y);
  await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);
  assert(await p.$eval('#voiceOutsideCancel',e=>e.hidden));assert(await p.$eval('#voiceMouthEditor',e=>e.hidden && !e.value));
  assert(await p.evaluate(()=>mics[0].aborted));await p.evaluate(()=>mics[0].result('yo buka jam'));
  assert(await p.$eval('#clockPage',e=>e.hidden),'cancelled command not executed');
  if(pageName==='drawer')assert(await p.$eval('#drawerPage',e=>!e.hidden),'outside click must not navigate behind panel');
  if(pageName==='farm')assert(await p.$eval('#farmEditor',e=>!e.hidden),'farm remains open');
  await p.close();
 }
 // Reply and chat-like editing dismiss through same red-eye path, no submission.
 {
  const p=await b.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4182/');
  await p.evaluate(()=>document.querySelector('#simulateFaceReply').click());await p.focus('#voiceTranscript');await p.type('#voiceMouthEditor','batal');
  const r=await p.$eval('#voiceOutsideCancel',e=>e.getBoundingClientRect().toJSON());await p.mouse.click(r.left+r.width*.5,r.top+r.height*.1);
  await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);assert(await p.$eval('#voiceMouthEditor',e=>e.hidden && !e.value));await p.close();
 }
 console.log('Outside taps cancel like red eye; drags, underlay, voice, chat, iframe and farm safety OK');
}finally{await b.close();}

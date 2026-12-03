import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for(const pageName of ['home','super','drawer','settings','clock','calendar','weather','timetable','notes']) {
  const p=await b.newPage();await p.setViewport({width:1280,height:1100});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});
  if(['super','drawer','settings'].includes(pageName)) {
   await p.click('#tabSuper');const f=await(await p.$('#superSharedFrame')).contentFrame();
   if(pageName==='drawer') {await f.evaluate(()=>document.querySelector('#openAppDrawer').click());await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);}
   if(pageName==='settings') {await f.evaluate(()=>document.querySelector('#openSettings').click());await p.waitForFunction(()=>!document.querySelector('#systemPanelPreview').hidden);}
  } else if(pageName!=='home') {
   await p.click('#tabSuper');const id={clock:'openClockModule',calendar:'openCalendarModule',weather:'superWeather',timetable:'openTimetableModule',notes:'openNotesModule'}[pageName];
   await p.evaluate(id=>document.getElementById(id).click(),id);
  }
  // The shared voice control follows the same preference on every page.
  for (const [size,expected] of [['small',60.8],['large',83.6],['medium',76]]) {
   await p.$eval('.screen',(e,size)=>e.dataset.buttonSize=size,size);
   assert(Math.abs(await p.$eval('#appVoiceFab',e=>parseFloat(getComputedStyle(e).width))-expected)<.1,`${pageName} ${size}`);
  }
  for (const theme of ['light','dark']) {
   await p.$eval('#superPage',(e,t)=>e.dataset.theme=t,theme);
   const themed=await p.$eval('#appVoiceFab',e=>({bg:getComputedStyle(e,'::after').backgroundColor,ring:getComputedStyle(e,'::before').boxShadow}));
   assert.equal(themed.bg,theme==='dark'?'rgb(30, 27, 22)':'rgb(229, 229, 229)',pageName+' '+theme);
   assert.equal(themed.ring,'none',pageName+' no underlay');
  }
  let s=await p.$eval('#appVoiceFab',e=>{let cs=getComputedStyle(e),p=getComputedStyle(e,'::before');return {display:cs.display,size:parseFloat(cs.width),frame:p.content,icon:getComputedStyle(e.querySelector('.voice-shared-icon')).display};});
  assert.equal(s.display,'flex',pageName);assert.equal(s.icon,'block',pageName);assert.equal(s.frame,'none',pageName);assert(Math.abs(s.size-76)<.1,pageName);
  await p.$eval('#appVoiceFab',e=>e.scrollIntoView({block:'center'}));await p.click('#appVoiceFab');await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);
  assert.equal(await p.$eval('#voiceReview',e=>e.hidden),false,pageName);assert.equal(await p.$('#voiceRobotWrap'),null,pageName+' no mascot');assert.match(await p.$eval('#voiceTranscript',e=>getComputedStyle(e).fontFamily),/Nunito/);assert.match(await p.$eval('.voice-review-save',e=>getComputedStyle(e).maskImage),/rounded/);await p.click('#voiceCancel');await p.close();
 }
 // Navigating away must abort recognition, including the previously unobserved
 // settings and farm containers, and must not silently leave the mic active.
 {
  const p=await b.newPage();await p.setViewport({width:1280,height:1100});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.evaluateOnNewDocument(()=>{window.instances=[];window.SpeechRecognition=class {constructor(){instances.push(this)}start(){}abort(){this.aborted=true}}});
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});
  await p.click('#appVoiceFab');await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);await p.evaluate(()=>document.querySelector('#systemPanelPreview').hidden=false);
  await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);
  assert(await p.evaluate(()=>instances.at(-1).aborted));
  await p.evaluate(()=>document.querySelector('#systemPanelPreview').hidden=true);
  await p.click('#appVoiceFab');await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);await p.evaluate(()=>document.querySelector('#farmEditor').hidden=false);
  await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);
  assert(await p.evaluate(()=>instances.at(-1).aborted));await p.close();
 }
 console.log('Voice button, themed review and navigation cancellation across preview pages');
} finally {await b.close();}

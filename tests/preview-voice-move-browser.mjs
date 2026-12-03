import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
const near=(a,b,t=1)=>assert(Math.abs(a-b)<t,`${a} != ${b}`);
try {for(const zoom of [50,100]) {
 const p=await browser.newPage();await p.setViewport({width:1280,height:1100});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.evaluateOnNewDocument(()=>{window.instances=[];window.SpeechRecognition=class{constructor(){instances.push(this)} start(){} stop(){} abort(){this.aborted=true}}});
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});await p.evaluate(()=>localStorage.removeItem('gt30-voice-position'));await p.reload({waitUntil:'load'});if(zoom===100){await p.click('#deviceZoomIn');await p.click('#deviceZoomIn');}
 await p.click('#tabSuper');await p.$eval('#appVoiceFab',e=>e.scrollIntoView({block:'center'}));
 const wait=ms=>p.evaluate(ms=>new Promise(r=>setTimeout(r,ms)),ms);
 const metrics=()=>p.evaluate(()=>{let r=e=>e.getBoundingClientRect().toJSON();return {fab:r(document.querySelector('#appVoiceFab')),screen:r(document.querySelector('.screen'))};});
 async function move(edge){let m=await metrics(),x=m.fab.left+m.fab.width/2,y=m.fab.top+m.fab.height/2,s=m.screen;
  await p.mouse.click(x,y);await wait(80);assert.equal(await p.evaluate(()=>instances.length),0,'first tap must not activate mic');
  await p.mouse.move(x,y);await p.mouse.down();await wait(550);
  const target={left:[s.left+1,s.top+s.height*.5],right:[s.right-1,s.top+s.height*.5],top:[s.left+s.width*.5,s.top+1],bottom:[s.left+s.width*.5,s.bottom-1]}[edge];
  await p.mouse.move(...target,{steps:8});await p.mouse.up();await wait(340);assert.equal(await p.evaluate(()=>instances.length),0,'moving must not activate mic');
  assert.equal(await p.evaluate(()=>JSON.parse(localStorage.getItem('gt30-voice-position')).edge),edge);
  m=await metrics();assert(m.fab.left>=s.left-.5 && m.fab.right<=s.right+.5 && m.fab.top>=s.top-.5 && m.fab.bottom<=s.bottom+.5);
 }
 for(const edge of ['left','top','right','bottom'])await move(edge);
 // Size changes keep the selected edge's center stable.
 let sized=await metrics();for(const size of ['small','large','medium']){await p.$eval('.screen',(e,size)=>e.dataset.buttonSize=size,size);await wait(20);let current=await metrics();near((sized.fab.left+sized.fab.width/2-sized.screen.left)/sized.screen.width,(current.fab.left+current.fab.width/2-current.screen.left)/current.screen.width,.006);near((sized.fab.top+sized.fab.height/2-sized.screen.top)/sized.screen.height,(current.fab.top+current.fab.height/2-current.screen.top)/current.screen.height,.006);}
 let before=await metrics();await p.reload({waitUntil:'load'});await p.click('#tabSuper');await p.$eval('#appVoiceFab',e=>e.scrollIntoView({block:'center'}));let after=await metrics();near((before.fab.left-before.screen.left)/before.screen.width,(after.fab.left-after.screen.left)/after.screen.width,.005);near((before.fab.top-before.screen.top)/before.screen.height,(after.fab.top-after.screen.top)/after.screen.height,.005);
 await p.click('#appVoiceFab');await wait(120);assert.equal(await p.evaluate(()=>instances.length),0);await p.waitForFunction(()=>instances.length===1);assert(!(await p.$eval('#voiceReview',e=>e.hidden)));await p.click('#voiceCancel');assert(await p.evaluate(()=>instances[0].aborted));
 await p.focus('#appVoiceFab');await p.keyboard.down('Alt');await p.keyboard.press('ArrowUp');await p.keyboard.up('Alt');assert.equal(await p.evaluate(()=>JSON.parse(localStorage.getItem('gt30-voice-position')).edge),'top');
 await p.click('#appVoiceFab');await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);let panel=await p.evaluate(()=>{let r=e=>e.getBoundingClientRect().toJSON();return {scale:document.querySelector('.screen').getBoundingClientRect().width/document.querySelector('.screen').offsetWidth,screen:r(document.querySelector('.screen')),fab:r(document.querySelector('#appVoiceFab')),panel:r(document.querySelector('#voiceReview')),cancel:r(document.querySelector('#voiceCancel')),text:r(document.querySelector('#voiceTranscript')),direction:document.querySelector('#voiceReview').dataset.direction}});assert.equal(panel.direction,'down');near(panel.cancel.top+Math.min(7*panel.scale,panel.cancel.width*.18)-panel.text.top,panel.screen.width*5/70.66972,1);assert(panel.panel.bottom<=panel.screen.bottom+.5);await p.click('#voiceCancel');await p.close();
} console.log('Two-tap hold and drag stays silent, snaps to four edges, persists, supports keyboard and top-edge review');}finally{await browser.close()}

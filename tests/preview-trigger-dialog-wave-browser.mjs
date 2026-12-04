import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {
 const p=await b.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'no-preference'}]);
 await p.evaluateOnNewDocument(()=>{window.SpeechRecognition=class {constructor(){window.rec=this}start(){}abort(){}};});
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4183/');await p.evaluate(()=>{localStorage.removeItem('gt30-voice-triggers-v1');document.querySelector('#tabSuper').click();});
 const f=await(await p.$('#superSharedFrame')).contentFrame();await f.$eval('#openSettings',e=>e.click());await p.waitForFunction(()=>!document.querySelector('#previewSettings').hidden);
 for(const theme of ['light','dark']){
  await p.$eval('#systemPanelPreview',(e,t)=>e.dataset.settingsTheme=t,theme);
  await p.$eval('#settingsTriggerOpen',e=>e.click());assert(await p.$eval('#settingsTriggerDialog',e=>e.open));
  const saved=await p.$eval('#settingsTriggerCommand',e=>e.value);
  const appearance=await p.$eval('#settingsTriggerCommand',e=>({color:getComputedStyle(e).color,background:getComputedStyle(e).backgroundColor,font:getComputedStyle(e).fontFamily,weight:getComputedStyle(e).fontWeight}));
  assert.notEqual(appearance.color,appearance.background);assert.match(appearance.font,/Nunito/);assert.equal(appearance.weight,'700');
  await p.$eval('#settingsTriggerCommand',e=>e.value='');await p.$eval('#settingsTriggerSave',e=>e.click());assert(await p.$eval('#settingsTriggerDialog',e=>e.open));assert.match(await p.$eval('#settingsTriggerInfo',e=>e.textContent),/Gunakan/);
  await p.$eval('#settingsTriggerCancel',e=>e.click());assert(!(await p.$eval('#settingsTriggerDialog',e=>e.open)));
  await p.$eval('#settingsTriggerOpen',e=>e.click());assert.equal(await p.$eval('#settingsTriggerCommand',e=>e.value),saved,'cancel restores saved value');
  await p.$eval('#settingsTriggerCommand',e=>e.value='halo launcher');await p.$eval('#settingsTriggerSave',e=>e.click());assert(!(await p.$eval('#settingsTriggerDialog',e=>e.open)));
 }
 await p.$eval('#systemPanelBack',e=>e.click());await p.evaluate(()=>{document.querySelector('#settingsVoiceOutput').checked=false;document.querySelector('#appVoiceFab').click()});
 await p.waitForSelector('#voiceReview.text-surface-open');await p.evaluate(()=>rec.onspeechstart());
 assert(await p.$eval('#voiceReviewMouth',e=>e.classList.contains('is-user-speaking')));
 assert.notEqual(await p.$eval('#voiceReviewMouth',e=>getComputedStyle(e).animationName),'voice-input-wave','browser recognition does not provide pitch samples');
 await p.evaluate(()=>rec.onspeechend());assert(!(await p.$eval('#voiceReviewMouth',e=>e.classList.contains('is-user-speaking'))));
 await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await p.evaluate(()=>rec.onspeechstart());
 assert.notEqual(await p.$eval('#voiceReviewMouth',e=>getComputedStyle(e).animationName),'voice-input-wave');
 await p.evaluate(()=>document.querySelector('#voiceCancel').click());await p.close();
 console.log('Themed trigger dialog, validation, cancel and simulated listening wave with reduced motion OK');
}finally{await b.close()}

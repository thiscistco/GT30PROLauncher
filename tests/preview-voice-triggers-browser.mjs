import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 const p=await b.newPage();await p.setViewport({width:1000,height:950});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.evaluateOnNewDocument(()=>{window.mockInstances=[];window.SpeechRecognition=class {constructor(){window.mockInstances.push(this)}start(){}abort(){}result(text,final){this.onresult({resultIndex:0,results:[Object.assign([{transcript:text}],{isFinal:final})]})}};});
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});await p.evaluate(()=>{localStorage.removeItem('gt30-voice-triggers-v1');document.querySelector('#tabSuper').click()});
 const f=await(await p.$('#superSharedFrame')).contentFrame();await f.evaluate(()=>document.querySelector('#openSettings').click());await p.waitForFunction(()=>!document.querySelector('#previewSettings').hidden);
 await p.$eval('#settingsVoiceTrigger',e=>{e.checked=true;e.dispatchEvent(new Event('change',{bubbles:true}));});
 await p.$eval('#settingsTriggerCommand',e=>e.value='halo launcher');await p.$eval('#settingsTriggerSave',e=>e.click());assert.match(await p.$eval('#settingsTriggerInfo',e=>e.textContent),/disimpan/);
 await p.$eval('#settingsTriggerTyping',e=>e.value='halo');await p.$eval('#settingsTriggerSave',e=>e.click());assert.match(await p.$eval('#settingsTriggerInfo',e=>e.textContent),/tidak boleh/);
 await p.$eval('#settingsTriggerTyping',e=>e.value='ketik');await p.$eval('#settingsTriggerSave',e=>e.click());await p.$eval('#systemPanelBack',e=>e.click());
 await p.click('#appVoiceFab');await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);await p.evaluate(()=>mockInstances[0].result('halo launcher',true));assert.match(await p.$eval('#voicePreviewStatus',e=>e.textContent),/Mode perintah aktif/);
 await p.evaluate(()=>mockInstances[0].result('buka kalender',true));assert(await p.$eval('#calendarPage',e=>e.hidden));await p.click('#voiceApprove');assert(!(await p.$eval('#calendarPage',e=>e.hidden)));
 await p.click('#appVoiceFab');await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);await p.evaluate(()=>mockInstances[1].result('robot apa kabar',true));await p.click('#voiceApprove');assert.match(await p.$eval('#voicePreviewStatus',e=>e.textContent),/belum tersedia/);await p.click('#voiceCancel');
 await p.reload({waitUntil:'load'});assert.equal(await p.$eval('#settingsVoiceTrigger',e=>e.checked),true);assert.equal(await p.$eval('#settingsTriggerCommand',e=>e.value),'halo launcher');
 console.log('Preview trigger settings, validation, distinct wake and content, approval and unavailable chatbot OK');
} finally {await b.close();}

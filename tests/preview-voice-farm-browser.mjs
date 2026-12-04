import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {const p=await b.newPage();await p.setViewport({width:1280,height:1100});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});
 await p.$eval('#settingsButtonSize',e=>{e.value='large';e.dispatchEvent(new Event('change',{bubbles:true}));});
 await p.click('#tabFarmEditor');await p.waitForFunction(()=>document.querySelector('#appVoiceFab').closest('.screen').id==='farmPhoneScreen');
 assert.equal(await p.$eval('#appVoiceFab',e=>getComputedStyle(e).display),'flex');assert(Math.abs(await p.$eval('#appVoiceFab',e=>parseFloat(getComputedStyle(e).width))-83.6)<.1,'farm voice size');await p.click('#appVoiceFab');await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);await p.click('#voiceCancel');
 await p.click('#tabHome');await p.waitForFunction(()=>!document.querySelector('#appVoiceFab').closest('.screen').id);await p.evaluate(()=>document.querySelector('#pathDraw').hidden=false);
 assert.equal(await p.$eval('#appVoiceFab',e=>getComputedStyle(e).display),'flex');await p.$eval('#appVoiceFab',e=>e.scrollIntoView({block:'center'}));await p.click('#appVoiceFab');await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);await p.click('#voiceCancel');await p.close();
 console.log('Voice control remains available in farm preview and during path editing');
}finally{await b.close()}

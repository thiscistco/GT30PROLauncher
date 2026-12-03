import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {
 const p=await browser.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/');
 await p.evaluate(()=>document.querySelector('#appVoiceFab').click());
 for(const [text,expected] of [['','neutral'],['Apa kabar?','thinking'],['Aku senang dan bahagia','happy'],['Saya sedih','sad'],['selamat, dia meninggal','sad'],['kesedihan','neutral'],['TERSENANGI','neutral'],['Terima kasih!','happy']]) {
  let actual=await p.evaluate(t=>{const box=document.querySelector('#voiceTranscript');box.value=t;box.dispatchEvent(new Event('input',{bubbles:true}));return document.querySelector('#voiceRobot').dataset.expression},text);assert.equal(actual,expected,text);
  await p.waitForFunction(()=>document.querySelector('#voiceRobot').complete && document.querySelector('#voiceRobot').naturalWidth>0);
 }
 await p.evaluate(()=>document.querySelector('#voiceCancel').click());assert.equal(await p.$eval('#voiceRobot',e=>e.dataset.expression),'neutral');
 await p.evaluate(()=>document.querySelector('#appVoiceFab').click());assert.equal(await p.$eval('#voiceRobot',e=>e.dataset.expression),'neutral');await p.close();
 console.log('Preview expression heuristic follows transcript, loads assets and resets');
}finally{await browser.close();}

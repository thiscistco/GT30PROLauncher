import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox'],headless:true});
try {
 const p=await b.newPage();await p.setViewport({width:1000,height:950});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.evaluateOnNewDocument(()=>{window.mics=[];window.SpeechRecognition=class{constructor(){mics.push(this)}start(){}abort(){}result(t){this.onresult({resultIndex:0,results:[Object.assign([{transcript:t}],{isFinal:true})]});}};});
 await p.goto(pathToFileURL(resolve('preview/index.html')).href);await p.evaluate(()=>{document.querySelector('#settingsVoiceOutput').checked=false;});await p.click('#tabSuper');
 // Since the free-cell refactor, the dormant fixture keeps the authored DOM order and places items via left/top; Android renders the native grid.
 let ids=await p.$$eval('#superGrid > *',xs=>xs.map(x=>x.id));
 assert.deepEqual(ids,['openClockModule','openCalendarModule','superWeather','openTimetableModule','openNotesModule','openFarmModule']);
 const style=await p.evaluate(()=>{const a=document.querySelector('#superBack'),b=document.querySelector('#superStar'); return [a.offsetWidth,b.offsetWidth,getComputedStyle(a).color,getComputedStyle(b).color,b.tagName]});assert.equal(style[0],style[1]);assert.equal(style[2],style[3]);assert.equal(style[4],'BUTTON');
 await p.$eval('#superSearch',e=>{e.value='abcdef';e.focus();e.setSelectionRange(2,4)});await p.click('#appVoiceFab');await p.waitForFunction(()=>mics.length===1);await p.evaluate(()=>mics[0].result('yo kalender'));await p.click('#voiceApprove');assert.equal(await p.$eval('#superSearch',e=>e.value),'abcdef');assert(!(await p.$eval('#calendarPage',e=>e.hidden)));
 await p.evaluate(()=>document.querySelector('#calendarBack').click());await p.click('#tabSuper');await p.$eval('#superSearch',e=>{e.value='abcdef';e.focus();e.setSelectionRange(0,0)});await p.click('#appVoiceFab');await p.waitForFunction(()=>mics.length===2);await p.evaluate(()=>mics[1].result('ketik rapat'));await p.evaluate(()=>document.querySelector('#superSort').focus());await p.click('#voiceApprove');assert.equal(await p.$eval('#superSearch',e=>e.value),'abcdef');assert(!(await p.$eval('#voiceReview',e=>e.hidden)));await p.click('#voiceCancel');
 await p.evaluate(()=>document.querySelector('#superStar').click());assert.equal(await p.$eval('#superSearch',e=>e.value),'');
 console.log('Dormant fixture DOM order, matching header button, command-only focus safety and target loss OK');
} finally {await b.close()}

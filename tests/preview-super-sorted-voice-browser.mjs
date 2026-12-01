import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox'],headless:true});
try {
 const p=await b.newPage();await p.setViewport({width:1000,height:950});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.goto(pathToFileURL(resolve('preview/index.html')).href);await p.click('#tabSuper');
 let ids=await p.$$eval('#superGrid > *',xs=>xs.map(x=>x.id));
 assert.deepEqual(ids,['openNotesModule','superWeather','openFarmModule','openTimetableModule','openClockModule','openCalendarModule']);
 const style=await p.evaluate(()=>{const a=document.querySelector('#superBack'),b=document.querySelector('#superStar'); return [a.offsetWidth,b.offsetWidth,getComputedStyle(a).color,getComputedStyle(b).color,b.tagName]});assert.equal(style[0],style[1]);assert.equal(style[2],style[3]);assert.equal(style[4],'BUTTON');
 await p.$eval('#superSearch',e=>{e.value='abcdef';e.focus();e.setSelectionRange(2,4)});await p.click('#appVoiceFab');await p.type('#voiceTranscript','yo kalender');await p.click('#voiceApprove');assert.equal(await p.$eval('#superSearch',e=>e.value),'abyo kalenderef');assert(await p.$eval('#calendarPage',e=>e.hidden));
 await p.$eval('#superSearch',e=>{e.focus();e.setSelectionRange(0,0)});await p.click('#appVoiceFab');await p.type('#voiceTranscript','ketik rapat');await p.evaluate(()=>document.querySelector('#superAddApp').focus());await p.click('#voiceApprove');assert.equal(await p.$eval('#superSearch',e=>e.value),'abyo kalenderef');assert(!(await p.$eval('#voiceReview',e=>e.hidden)));await p.click('#voiceCancel');
 await p.click('#superStar');assert.equal(await p.$eval('#superSearch',e=>e.value),'');
 console.log('Alphabetical grid, matching header button, literal focused dictation and target loss OK');
} finally {await b.close()}

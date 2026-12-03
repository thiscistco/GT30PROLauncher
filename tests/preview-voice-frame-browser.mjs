import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {for(const theme of ['light','dark'])for(const zoom of [.25,.5,1,2]) {
 const p=await b.newPage();await p.setViewport({width:1280,height:1100});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});await p.click('#tabSuper');
 await p.evaluate(({theme,zoom})=>{document.documentElement.style.setProperty('--preview-zoom',zoom);document.querySelector('#superPage').dataset.theme=theme;},{theme,zoom});
 const inspect=e=>({width:parseFloat(getComputedStyle(e).width),under:getComputedStyle(e,'::before').content,plate:getComputedStyle(e,'::after').boxShadow});
 const state=await p.$eval('#appVoiceFab',inspect);assert.equal(state.under,'none');assert(!state.plate.includes('inset'));assert.equal(state.width,76);
 await p.$eval('#appVoiceFab',e=>e.scrollIntoView({block:'center'}));await p.click('#appVoiceFab');await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);
 const cross=await p.$eval('#voiceCancel',inspect);assert.equal(cross.width,state.width);assert.equal(cross.under,'none');assert(!cross.plate.includes('inset'));
 await p.click('#voiceCancel');assert(await p.$eval('#voiceReview',e=>e.hidden));await p.close();
}console.log('Raised voice and cross without recessed underlay across themes and zoom');}finally{await b.close();}

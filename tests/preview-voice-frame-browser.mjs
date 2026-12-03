import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {for(const theme of ['light','dark'])for(const zoom of [.25,.5,1,2]) {
 const p=await b.newPage();await p.setViewport({width:1280,height:1100});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});await p.click('#tabSuper');
 await p.evaluate(({theme,zoom})=>{document.documentElement.style.setProperty('--preview-zoom',zoom);document.querySelector('#superPage').dataset.theme=theme;},{theme,zoom});
 const inspect=e=>({width:parseFloat(getComputedStyle(e).width),under:getComputedStyle(e,'::before').content,plate:getComputedStyle(e,'::after').boxShadow});
 const state=await p.$eval('#appVoiceFab',inspect);assert.notEqual(state.under,'none');assert(!state.plate.includes('inset'));assert.equal(state.width,76);
 const fabIcon=await p.$eval('#appVoiceFab',e=>{let a=e.getBoundingClientRect(),b=e.querySelector('.voice-shared-icon').getBoundingClientRect();return [a.left+a.width/2,b.left+b.width/2,a.top+a.height/2,b.top+b.height/2,b.width/a.width,getComputedStyle(e,'::before').boxShadow,getComputedStyle(e,'::after').backgroundImage,parseFloat(getComputedStyle(e,'::after').width),parseFloat(getComputedStyle(e,'::before').width)]});
 assert(Math.abs(fabIcon[0]-fabIcon[1])<1 && Math.abs(fabIcon[2]-fabIcon[3])<1);assert(Math.abs(fabIcon[4]-40/76)<.02);assert.match(fabIcon[5],/inset/);assert.match(fabIcon[6],/linear-gradient/);assert(Math.abs(fabIcon[7]-(state.width-14))<.1);assert(Math.abs(fabIcon[8]-state.width*.96)<.1);
 await p.$eval('#appVoiceFab',e=>e.scrollIntoView({block:'center'}));await p.click('#appVoiceFab');await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);
 assert.equal(await p.$('.voice-review-wave'),null);
 const cross=await p.$eval('#voiceCancel',inspect);assert.equal(cross.width,state.width);assert.equal(cross.under,'none');assert(!cross.plate.includes('inset'));
 await p.click('#voiceCancel');assert(await p.$eval('#voiceReview',e=>e.hidden));await p.close();
}console.log('Voice toggle track and raised cross across themes and zoom');}finally{await b.close();}

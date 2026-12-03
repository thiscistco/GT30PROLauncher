import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {for(const theme of ['light','dark'])for(const zoom of [.25,.5,1,2]) {
 const p=await b.newPage();await p.setViewport({width:1280,height:1100});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});await p.click('#tabSuper');
 await p.evaluate(({theme,zoom})=>{document.documentElement.style.setProperty('--preview-zoom',zoom);document.querySelector('#superPage').dataset.theme=theme;},{theme,zoom});
 const inspect=e=>({width:parseFloat(getComputedStyle(e).width),under:getComputedStyle(e,'::before').content,plate:getComputedStyle(e,'::after').boxShadow});
 const state=await p.$eval('#appVoiceFab',inspect);assert.notEqual(state.under,'none');assert(!state.plate.includes('inset'));assert.equal(state.width,76);
 const fabIcon=await p.$eval('#appVoiceFab',e=>{let a=e.getBoundingClientRect(),b=e.querySelector('.voice-shared-icon').getBoundingClientRect();return [a.left+a.width/2,b.left+b.width/2,a.top+a.height/2,b.top+b.height/2,b.width/a.width,getComputedStyle(e,'::before').boxShadow,getComputedStyle(e,'::after').backgroundImage]});
 assert(Math.abs(fabIcon[0]-fabIcon[1])<1 && Math.abs(fabIcon[2]-fabIcon[3])<1);assert(Math.abs(fabIcon[4]-.32)<.02);assert.match(fabIcon[5],/inset/);assert.match(fabIcon[6],/linear-gradient/);
 await p.$eval('#appVoiceFab',e=>e.scrollIntoView({block:'center'}));await p.click('#appVoiceFab');await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);
 const wave=await p.$eval('.voice-review-wave',e=>{let a=e.getBoundingClientRect(),i=e.querySelector('i'),b=i.getBoundingClientRect();return {track:getComputedStyle(e,'::before').boxShadow,plate:getComputedStyle(e,'::after').backgroundImage,position:getComputedStyle(i).position,x:a.left+a.width/2-b.left-b.width/2,y:a.top+a.height/2-b.top-b.height/2,ratio:b.width/a.width}});
 assert.match(wave.track,/inset/);assert.match(wave.plate,/linear-gradient/);assert.equal(wave.position,'absolute');assert(Math.abs(wave.x)<1 && Math.abs(wave.y)<1 && Math.abs(wave.ratio-.32)<.02);
 const cross=await p.$eval('#voiceCancel',inspect);assert.equal(cross.width,state.width);assert.equal(cross.under,'none');assert(!cross.plate.includes('inset'));
 await p.click('#voiceCancel');assert(await p.$eval('#voiceReview',e=>e.hidden));await p.close();
}console.log('Voice toggle track and raised cross across themes and zoom');}finally{await b.close();}

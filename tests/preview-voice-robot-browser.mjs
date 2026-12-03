import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {
 for(const edge of ['left','right','top','bottom'])for(const size of ['small','medium','large'])for(const theme of ['light','dark']) {
  const p=await browser.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/');
  await p.evaluate(({size,theme})=>{document.querySelector('.stage .screen').dataset.buttonSize=size;document.querySelector('#superPage').dataset.theme=theme;},{size,theme});
  await p.focus('#appVoiceFab');await p.keyboard.down('Alt');await p.keyboard.press(({left:'ArrowLeft',right:'ArrowRight',top:'ArrowUp',bottom:'ArrowDown'})[edge]);await p.keyboard.up('Alt');
  const g=await p.evaluate(()=>{document.querySelector('#appVoiceFab').click();let img=document.querySelector('#voiceRobot'),box=document.querySelector('#voiceTranscript'),wrap=document.querySelector('#voiceRobotWrap'),screen=document.querySelector('.stage .screen');let i=img.getBoundingClientRect(),t=box.getBoundingClientRect();return {hidden:wrap.hidden,complete:img.complete,natural:img.naturalWidth,img:i.toJSON(),text:t.toJSON(),screen:screen.getBoundingClientRect().toJSON(),side:wrap.dataset.side,z:parseInt(getComputedStyle(wrap).zIndex),pointer:getComputedStyle(wrap).pointerEvents};});
  assert(!g.hidden && g.complete && g.natural>0);assert(g.img.height>0 && g.img.width>0);
  assert(g.side==='above'?g.img.bottom<=g.text.top+.3:g.img.top>=g.text.bottom-.3,JSON.stringify(g));
  assert(g.img.left>=g.screen.left-.3 && g.img.right<=g.screen.right+.3 && g.img.top>=g.screen.top-.3 && g.img.bottom<=g.screen.bottom+.3,JSON.stringify(g));
  assert(g.z>15);assert.equal(g.pointer,'none');if(edge==='top')assert.equal(g.side,'below');if(edge==='bottom')assert.equal(g.side,'above');
  await p.evaluate(()=>document.querySelector('#voiceCancel').click());assert(await p.$eval('#voiceRobotWrap',e=>e.hidden));await p.close();
 }
 // Paused animation: robot appears only after text reveal and disappears on interruption.
 const p=await browser.newPage();await p.setViewport({width:1100,height:1050});await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/');
 await p.evaluate(()=>{document.querySelector('#appVoiceFab').click();for(const a of document.querySelector('#voiceTranscript').getAnimations())a.pause();});
 assert(await p.$eval('#voiceRobotWrap',e=>e.hidden));await p.evaluate(()=>{let a=document.querySelector('#voiceTranscript').getAnimations()[0];a.currentTime=639;});assert(await p.$eval('#voiceRobotWrap',e=>e.hidden));
 await p.evaluate(()=>document.querySelector('#voiceTranscript').getAnimations()[0].finish());await p.waitForFunction(()=>!document.querySelector('#voiceRobotWrap').hidden);await p.evaluate(()=>document.querySelector('#voiceCancel').click());assert(await p.$eval('#voiceRobotWrap',e=>e.hidden));
 await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);
 await p.evaluate(()=>document.querySelector('#appVoiceFab').click());await p.evaluate(()=>document.querySelector('#voiceCancel').click());
 assert(await p.$eval('#voiceRobotWrap',e=>e.hidden));await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);assert(await p.$eval('#voiceRobotWrap',e=>e.hidden));
 await p.evaluate(()=>document.querySelector('#appVoiceFab').click());await p.waitForFunction(()=>!document.querySelector('#voiceRobotWrap').hidden);assert(await p.$eval('#voiceRobotWrap',e=>!e.hidden));
 const scroll=await p.evaluate(()=>{let t=document.querySelector('#voiceTranscript'),w=document.querySelector('#voiceRobotWrap');t.value='perintah panjang '.repeat(200)+'akhir';t.dispatchEvent(new Event('input',{bubbles:true}));t.scrollTop=t.scrollHeight;return {max:t.scrollTop,scroll:t.scrollHeight,client:t.clientHeight,wrap:w.getBoundingClientRect().toJSON(),text:t.getBoundingClientRect().toJSON(),bottom:parseFloat(getComputedStyle(t).paddingBottom),scale:t.getBoundingClientRect().width/t.offsetWidth};});
 assert(scroll.max>0 && scroll.scroll>scroll.client);assert(scroll.wrap.bottom<=scroll.text.top+.3 || scroll.wrap.top>=scroll.text.bottom-.3);
 await p.close();console.log('Robot appears only after text opens, hides on close and floats outside the text panel across edges, sizes and themes');
}finally{await browser.close();}

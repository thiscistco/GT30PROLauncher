import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
const near=(a,b,t=.8)=>assert(Math.abs(a-b)<t,`${a} != ${b}`);
try {
 for(const edge of ['left','right','top','bottom']) for(const size of ['small','medium','large']) {
  const p=await browser.newPage();await p.setViewport({width:1100,height:1050});
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});
  await p.evaluate(size=>document.querySelector('.stage .screen').dataset.buttonSize=size,size);
  await p.focus('#appVoiceFab');await p.keyboard.down('Alt');await p.keyboard.press(({left:'ArrowLeft',right:'ArrowRight',top:'ArrowUp',bottom:'ArrowDown'})[edge]);await p.keyboard.up('Alt');
  const g=await p.evaluate(()=>{
   let fab=document.querySelector('#appVoiceFab'), panel=document.querySelector('#voiceReview'), text=document.querySelector('#voiceTranscript'),yes=document.querySelector('#voiceApprove'),no=document.querySelector('#voiceCancel'),frame=document.querySelector('#voiceReviewFrame');
   fab.click();let pa=panel.getAnimations()[0],lift=panel.getAnimations()[1],ta=text.getAnimations()[0],ya=yes.getAnimations()[0],na=no.getAnimations()[0],fa=frame.getAnimations()[0];pa.pause();lift.pause();ta.pause();ya.pause();na.pause();fa.pause();
   const sample=t=>{pa.currentTime=Math.min(t,320);lift.currentTime=t;ta.currentTime=t;ya.currentTime=na.currentTime=fa.currentTime=Math.min(t,320);let r=e=>e.getBoundingClientRect().toJSON();return {panel:r(panel),text:r(text),frame:r(frame)}};
   return {zero:sample(0),during:sample(160),panelDone:sample(320),textMid:sample(480),end:sample(640),settled:sample(800),side:text.dataset.side,anchor:getComputedStyle(text).transformOrigin,shadow:getComputedStyle(panel).boxShadow,opacity:getComputedStyle(text).opacity,textMouthHidden:document.querySelector('#voiceReviewTextMouth').hidden};
  });
  near(g.zero.text.height,0);near(g.during.text.height,0);near(g.panelDone.text.height,0);
  assert(g.textMid.text.height>0 && g.textMid.text.height<g.end.text.height,JSON.stringify(g));
  near(g.textMid.text.top,g.end.text.top);near(g.end.panel.top,g.settled.panel.top,.1);near(g.end.text.bottom,g.settled.text.bottom,.1);
  near(g.end.text.top,g.end.frame.bottom,2);assert(g.end.text.height<=1 && g.opacity==='0' && g.textMouthHidden,'the old text surface is not reserved above or below the eye frame');
  assert(g.end.text.left>=g.end.frame.left-.4 && g.end.text.right<=g.end.frame.right+.4,JSON.stringify(g));
  assert.equal(g.side,edge==='top'?'below':'above');
  assert.equal(g.shadow,'none');
  // Cancel: the field shrinks first, then the controls collapse toward the button.
  await p.evaluate(()=>document.querySelector('#voiceCancel').click());
  await p.waitForFunction(()=>document.querySelector('#voiceTranscript').hidden);
  await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);
  assert(await p.$eval('#voiceTranscript',e=>e.hidden));await p.close();
 }
 // Interrupt both stages, then reopen: no stale reveal may leak into a later session.
 for(const interrupt of [120,480]) {
  const p=await browser.newPage();await p.setViewport({width:1100,height:1050});await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});
  await p.evaluate(t=>{let f=document.querySelector('#appVoiceFab'),panel=document.querySelector('#voiceReview'),box=document.querySelector('#voiceTranscript');f.click();let a=panel.getAnimations()[0],b=box.getAnimations()[0];a.pause();b.pause();a.currentTime=Math.min(t,320);b.currentTime=t;document.querySelector('#voiceCancel').click();},interrupt);
  await p.waitForFunction(()=>document.querySelector('#voiceTranscript').hidden);await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);
  await p.evaluate(()=>document.querySelector('#appVoiceFab').click());await p.waitForFunction(()=>!document.querySelector('#voiceTranscript').hidden);
  await p.waitForFunction(()=>document.querySelector('#voiceTranscript').getAnimations().length===0);assert(await p.$eval('#voiceTranscript',e=>!e.hidden && e.getBoundingClientRect().width>0));await p.evaluate(()=>document.querySelector('#voiceCancel').click());await p.close();
 }
 for(const theme of ['light','dark']) {
  const p=await browser.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});
  await p.$eval('#superPage',(e,t)=>e.dataset.theme=t,theme);await p.evaluate(()=>document.querySelector('#appVoiceFab').click());
  const colors=await p.evaluate(()=>['#voiceReview','#voiceTranscript'].map(s=>{let cs=getComputedStyle(document.querySelector(s));return [cs.backgroundColor,cs.boxShadow,getComputedStyle(document.querySelector(s),'::placeholder').color]}));
  assert.equal(colors[0][0],'rgba(0, 0, 0, 0)');assert.equal(colors[0][1],'none');
  assert.equal(colors[1][0],'rgba(0, 0, 0, 0)');assert.equal(colors[1][1],'none',theme+' transcript panel frame must be removed');
  assert.equal(colors[1][2],theme==='dark'?'rgb(198, 190, 176)':'rgb(104, 104, 104)');await p.close();
 }
 // Reduced motion: both halves appear immediately; long text remains scrollable.
 {
  const p=await browser.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});
  await p.evaluate(()=>document.querySelector('#appVoiceFab').click());
  const state=await p.evaluate(()=>{let t=document.querySelector('#voiceTranscript'),v=document.querySelector('#voiceReview'),f=document.querySelector('#voiceReviewFrame'),s=document.querySelector('.screen').getBoundingClientRect();t.value='Perintah panjang '.repeat(250);t.dispatchEvent(new Event('input',{bubbles:true}));let a=t.getBoundingClientRect(),b=v.getBoundingClientRect(),fr=f.getBoundingClientRect();return {top:a.top,height:a.height,bottom:a.bottom,panelTop:b.top,panelHeight:b.height,frameTop:fr.top,frameBottom:fr.bottom,screenTop:s.top,screenBottom:s.bottom,side:t.dataset.side,scroll:t.scrollHeight,client:t.clientHeight,overflow:getComputedStyle(t).overflowY,opacity:getComputedStyle(t).opacity,textMouthHidden:document.querySelector('#voiceReviewTextMouth').hidden,animations:t.getAnimations().length};});
  assert(state.top>=state.screenTop-.4 && state.bottom<=state.screenBottom+.4);
  assert(Math.abs(state.top-state.frameBottom)<=2);assert(state.height<=1 && state.opacity==='0' && state.textMouthHidden);
  assert(state.scroll>state.client);assert.equal(state.overflow,'auto');assert.equal(state.animations,0);
  await p.evaluate(()=>document.querySelector('#voiceCancel').click());assert(await p.$eval('#voiceReview',e=>e.hidden));await p.close();
 }
 console.log('Eye frame reveal without a text surface, edge fallback, cancellation and reduced motion OK');
} finally {await browser.close();}

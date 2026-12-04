import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try {
 for(const action of ['voiceCancel','voiceApprove']) {
  const page=await browser.newPage();await page.setViewport({width:1100,height:1050});
  await page.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'no-preference'}]);
  await page.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/');
  await page.evaluate(()=>document.querySelector('#appVoiceFab').click());
  await page.waitForSelector('#voiceReview.text-surface-open');
  const state=await page.evaluate(()=>{
   const icons=[...document.querySelectorAll('#voiceReview button span')];
   const animations=icons.map(e=>e.getAnimations().find(a=>a.animationName==='voice-eye-blink'));
   animations.forEach(a=>{a.pause();a.currentTime=4000;});
   const measure=()=>icons.map(e=>({eye:e.getBoundingClientRect().height,button:e.parentElement.getBoundingClientRect().toJSON()}));
   const open=measure();animations.forEach(a=>a.currentTime=4120);const closed=measure();
   return {open,closed,labels:icons.map(e=>e.parentElement.getAttribute('aria-label'))};
  });
  for(let i=0;i<2;i++) {assert(state.closed[i].eye<state.open[i].eye*.14);assert.equal(state.closed[i].button.height,state.open[i].button.height);}
  assert.deepEqual(state.labels,['Batalkan dan selesaikan suara','Setujui dan selesaikan suara']);
  if(action==='voiceApprove')await page.$eval('#voiceTranscript',e=>{e.value='yo buka kalender';e.dispatchEvent(new Event('input',{bubbles:true}));});
  await page.click('#'+action);await page.waitForFunction(()=>document.querySelector('#voiceReview').hidden);
  assert.equal(await page.$eval('#voiceReview',e=>e.getAnimations({subtree:true}).some(a=>a.animationName==='voice-eye-blink')),false);
  await page.close();
 }
 const page=await browser.newPage();await page.setViewport({width:1100,height:1050});
 await page.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await page.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/');
 await page.evaluate(()=>document.querySelector('#appVoiceFab').click());
 assert.equal(await page.$eval('#voiceReview',e=>e.getAnimations({subtree:true}).some(a=>a.animationName==='voice-eye-blink')),false);
 await page.click('#voiceCancel');await page.close();
 console.log('Idle blink scales only eye art, preserves click targets, stops on close and respects reduced motion');
} finally {await browser.close();}

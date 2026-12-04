import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
const near=(a,b,t=.2)=>assert(Math.abs(a-b)<t,`${a} != ${b}`);
try {
 for(const viewport of [390,1100])for(const theme of ['light','dark'])for(const size of ['small','medium','large'])for(const zoom of [.5,1]){
  const page=await browser.newPage();await page.setViewport({width:viewport,height:1050});
  await page.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await page.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4182/');
  await page.evaluate(({theme,size,zoom})=>{document.querySelector('#superPage').dataset.theme=theme;document.querySelector('.screen').dataset.buttonSize=size;document.documentElement.style.setProperty('--preview-zoom',zoom);},{theme,size,zoom});
  await page.click('#mouthSimulator summary');await page.click('[data-mouth-pose="o"]');
  for(const text of ['', 'a'.repeat(250)]){
   const g=await page.evaluate(text=>{
    const box=document.querySelector('#voiceTranscript');box.value=text;box.dispatchEvent(new Event('input',{bubbles:true}));
    const r=s=>document.querySelector(s).getBoundingClientRect().toJSON();
    return {inner:r('.voice-mouth-inner'),outer:r('#voiceReviewMouth'),eye:r('#voiceReviewFrame'),panel:r('#voiceTranscript'),screen:r('.screen')};
   },text);
   near(g.inner.width,g.inner.height,.12);assert(g.inner.width>0,'O visible');
   assert(g.outer.width<=g.eye.width+1);assert(g.outer.bottom<=g.panel.bottom-g.screen.width*5/70.66972+1);
   near(g.inner.top-g.outer.top,g.inner.left-g.outer.left,.15);
  }
  await page.close();
 }
 // Idle CSS animation uses the same staged downward/sideways sequence as Android.
 const page=await browser.newPage();await page.setViewport({width:1100,height:1050});
 await page.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'no-preference'}]);
 await page.evaluateOnNewDocument(()=>{Object.defineProperty(window,'speechSynthesis',{value:{getVoices(){return []},cancel(){}}});});
 await page.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4182/');
 await page.evaluate(()=>document.querySelector('#appVoiceFab').click());
 await page.waitForFunction(()=>document.querySelector('#voiceMouthGreeting').hidden);
 await page.waitForSelector('#voiceReview.text-surface-open');
 const stages=await page.evaluate(()=>{
  const mouth=document.querySelector('#voiceReviewMouth'),inner=document.querySelector('.voice-mouth-inner');
  const a=mouth.getAnimations().find(x=>x.constructor.name==='CSSAnimation');a.pause();
  return [8000,8450,8990,9440,9799].map(t=>{a.currentTime=t;const r=e=>e.getBoundingClientRect().toJSON();return {outer:r(mouth),inner:r(inner)};});
 });
 for(const g of stages){near(g.outer.top,stages[0].outer.top);near(g.inner.top,stages[0].inner.top);}
 near(stages[0].outer.width,stages[1].outer.width);assert(stages[1].inner.height>stages[0].inner.height);
 near(stages[1].outer.height,stages[2].outer.height);assert(stages[2].inner.width>stages[1].inner.width);
 near(stages[2].outer.width,stages[3].outer.width);assert(stages[3].inner.height>stages[2].inner.height);
 near(stages[4].outer.width,stages[0].outer.width);near(stages[4].outer.height,stages[0].outer.height);
 const rest=stages[0].inner;
 await page.click('#voiceCancel');await page.click('#mouthSimulator summary');await page.click('[data-mouth-pose="m"]');
 await page.evaluate(()=>{for(const a of document.querySelector('#voiceReviewFace').getAnimations())if(a.constructor.name==='Animation')a.finish();});
 const m=await page.$eval('.voice-mouth-inner',e=>e.getBoundingClientRect().toJSON());
 near(rest.width,m.width);near(rest.height,m.height);
 await page.close();
 console.log('O remains circular across sizes, themes, zoom and text growth; idle matches M and staged yawn');
} finally {await browser.close();}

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
  await page.click('#mouthSimulator summary');await page.click('[data-mouth-pose="mo"]');
  for(const text of ['', 'a'.repeat(250)]){
   const g=await page.evaluate(text=>{
    const box=document.querySelector('#voiceTranscript');box.value=text;box.dispatchEvent(new Event('input',{bubbles:true}));
    const r=s=>document.querySelector(s).getBoundingClientRect().toJSON();
    return {inner:r('#voiceReviewMouth .voice-mouth-inner'),outer:r('#voiceReviewMouth'),eye:r('#voiceReviewFrame'),panel:r('#voiceTranscript'),screen:r('.screen')};
   },text);
   near(g.inner.width,g.inner.height,.12);assert(g.inner.width>0,'O visible');
   assert(g.outer.width<=g.eye.width+1);assert(g.outer.bottom<=g.panel.bottom-g.screen.width*5/70.66972+1);
   near(g.inner.top-g.outer.top,g.inner.left-g.outer.left,.15);
  }
  await page.close();
 }
 console.log('O remains circular across sizes, themes, zoom and text growth');
} finally {await browser.close();}

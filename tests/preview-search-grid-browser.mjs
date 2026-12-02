import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
const near=(a,b)=>assert(Math.abs(a-b)<2.5,`${a} vs ${b}`);
const base=process.env.PREVIEW_URL||'http://127.0.0.1:4173/';
try {
 for(const width of [320,1280]) for(const theme of ['light','dark']) for(const mode of ['super','drawer']) {
  const p=await browser.newPage(); await p.setViewport({width,height:1100});
  await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]); await p.goto(base,{waitUntil:'load'}); await p.click('#tabSuper');
  if(theme==='dark') await p.evaluate(()=>{let f=document.querySelector('#superSharedFrame');f.contentWindow.location.replace(f.contentWindow.location.href.split('#')[0]+'#dark-super-idle');});
  let frame=await(await p.$('#superSharedFrame')).contentFrame();
  if(mode==='drawer') {await frame.evaluate(()=>document.querySelector('#openAppDrawer').click()); await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);}
  for(const zoom of [.25,.5,1,2]) {
   await p.evaluate(z=>document.documentElement.style.setProperty('--preview-zoom',z),zoom);
   const m=await p.evaluate(()=>{const screen=document.querySelector('.stage .screen').getBoundingClientRect(), iframe=document.querySelector('#superSharedFrame'), fr=iframe.getBoundingClientRect(), search=iframe.contentDocument.querySelector('.search-field').getBoundingClientRect(), scale=fr.width/iframe.offsetWidth; return {bottom:screen.bottom,width:screen.width,center:fr.top+(search.top+search.height/2)*scale};});
   near(m.bottom-m.center,140*m.width/70.66972);
  }
  await p.close();
 }
 // Exercise Android's appended CSS at ordinary and short viewport sizes.
 for(const [width,height] of [[360,800],[400,900],[320,480],[700,300]]) for(const mode of ['super','drawer']) {
  const p=await browser.newPage();await p.setViewport({width,height});await p.goto(base+'super-app.html#light-'+mode+'-idle',{waitUntil:'load'});await p.addStyleTag({url:base+'super-app-android.css'});
  const g=await p.evaluate(()=>{let r=document.querySelector('.search-field').getBoundingClientRect();return {top:r.top,bottom:r.bottom,center:(r.top+r.bottom)/2,height:r.height};});
  near(g.center,Math.max(g.height/2,height-140*width/70.66972));assert(g.top>=0 && g.bottom<=height);
  await p.type('#superSearchInput','tes'); assert.equal(await p.$eval('#superSearchInput',e=>e.value),'tes'); await p.close();
 }
 console.log('Search center follows 14 cm grid in both modes and themes, with short viewport fallback');
} finally {await browser.close();}

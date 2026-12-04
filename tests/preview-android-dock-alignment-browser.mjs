import assert from 'node:assert/strict';import fs from 'node:fs/promises';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const css=await fs.readFile('preview/super-app.css','utf8'),android=await fs.readFile('preview/super-app-android.css','utf8');
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for(const width of [320,360,405,540])for(const density of [1,1.5,2,2.625,3])for(const theme of ['light','dark'])for(const mode of ['super','drawer']) {
  const p=await browser.newPage();await p.setViewport({width,height:700,deviceScaleFactor:density});await p.setRequestInterception(true);
  p.on('request',req=>{if(new URL(req.url()).pathname.endsWith('/super-app.css'))req.respond({status:200,contentType:'text/css',body:css+'\n'+android});else req.continue();});
  await p.goto((process.env.PREVIEW_URL||'http://127.0.0.1:4173/')+`super-app.html#${theme}-${mode}-idle`,{waitUntil:'load'});
  const actual=await p.evaluate(()=>{let mid=sel=>{let r=document.querySelector(sel).getBoundingClientRect();return innerHeight-(r.top+r.height/2)};let r=document.querySelector('.page-switch').getBoundingClientRect(),s=document.querySelector('.dock-settings').getBoundingClientRect();return {centers:[mid('.page-switch'),mid('.dock-settings')],left:r.left,bottom:innerHeight-r.bottom,settingsRight:s.right,shadow:getComputedStyle(document.querySelector('.dock-settings')).boxShadow,track:getComputedStyle(document.querySelector('.page-switch')).boxShadow,grouped:document.querySelector('.page-switch').parentElement===document.querySelector('.dock-settings').parentElement};});
  const physicalWidth=Math.round(width*density), nativeMargin=Math.round(16*density)+Math.round(10*physicalWidth/70.9*25.4/96),nativeSize=Math.round(76*density),control=15*96/25.4*density,natural=nativeMargin+(nativeSize-control)/2,cap=(physicalWidth-2*density-physicalWidth*(1.25/70.66972)-1.05*(3*control+(8+96/25.4)*density+nativeSize))/2,anchor=Math.min(natural,Math.max(0,cap)),expected=(anchor+control/2)/density,voiceRight=Math.round(anchor)/density;
  assert(actual.grouped);assert(actual.shadow.includes('10px')&&actual.track.includes('9px'),JSON.stringify(actual));assert(Math.abs(actual.left-actual.bottom)<.1,JSON.stringify(actual));assert(actual.settingsRight<width-voiceRight-nativeSize/density,JSON.stringify({width,density,actual}));for(const x of actual.centers)assert(Math.abs(x-expected)<1.5/density,JSON.stringify({width,density,mode,actual,expected}));assert(Math.abs(actual.left-voiceRight)<1.5/density,JSON.stringify({width,density,actual,voiceRight}));assert(Math.abs(actual.centers[0]-actual.centers[1])<.05,JSON.stringify(actual));
  await p.close();
 }
 console.log('Android CSS: equal dock margins, stronger shadows and native voice alignment across widths, densities, themes and modes');
}finally{await browser.close();}

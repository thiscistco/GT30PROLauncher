import assert from 'node:assert/strict';import fs from 'node:fs/promises';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const css=await fs.readFile('preview/super-app.css','utf8'),android=await fs.readFile('preview/super-app-android.css','utf8');
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for(const width of [320,360,405,540])for(const density of [1,1.5,2,2.625,3])for(const mode of ['super','drawer']) {
  const p=await browser.newPage();await p.setViewport({width,height:700,deviceScaleFactor:density});await p.setRequestInterception(true);
  p.on('request',req=>{if(new URL(req.url()).pathname.endsWith('/super-app.css'))req.respond({status:200,contentType:'text/css',body:css+'\n'+android});else req.continue();});
  await p.goto((process.env.PREVIEW_URL||'http://127.0.0.1:4173/')+`super-app.html#light-${mode}-idle`,{waitUntil:'load'});
  const actual=await p.evaluate(()=>{let mid=sel=>{let r=document.querySelector(sel).getBoundingClientRect();return innerHeight-(r.top+r.height/2)};return [mid('.page-switch'),mid('.dock-settings')];});
  const physicalWidth=Math.round(width*density), nativeMargin=Math.round(16*density)+Math.round(10*physicalWidth/70.9*25.4/96),nativeSize=Math.round(76*density),expected=(nativeMargin+nativeSize/2)/density;
  for(const x of actual)assert(Math.abs(x-expected)<1.5/density,JSON.stringify({width,density,mode,actual,expected}));assert(Math.abs(actual[0]-actual[1])<.05,JSON.stringify(actual));
  await p.close();
 }
 console.log('Android CSS override follows native voice position across widths, densities, both modes and pixel rounding');
}finally{await browser.close();}

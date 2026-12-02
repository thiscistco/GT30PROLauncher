import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const css=await fs.readFile('preview/super-app.css','utf8'),android=await fs.readFile('preview/super-app-android.css','utf8');
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for(const width of [320,405]) for(const mode of ['super','drawer']) for(const icon of [.8,1,1.2]) for(const font of [.8,1,1.2]) {
  const p=await b.newPage();await p.setViewport({width,height:700,deviceScaleFactor:2.625});await p.setRequestInterception(true);
  p.on('request',req=>{if(new URL(req.url()).pathname.endsWith('/super-app.css'))req.respond({status:200,contentType:'text/css',body:css+'\n'+android+`\n:root { --icon-scale:${icon}; --font-scale:${font}; }`});else req.continue();});
  await p.goto((process.env.PREVIEW_URL||'http://127.0.0.1:4173/')+`super-app.html#light-${mode}-idle`,{waitUntil:'load'});
  const x=await p.evaluate(()=>{let rect=e=>e.getBoundingClientRect().toJSON(),field=document.querySelector('.search-field'),glyph=document.querySelector('.search-icon'),input=document.querySelector('#superSearchInput'),dock=document.querySelector('.page-switch');return {field:rect(field),glyph:rect(glyph),input:rect(input),font:parseFloat(getComputedStyle(input).fontSize),dock:rect(dock),settings:rect(document.querySelector('.dock-settings')),icon:rect(document.querySelector('.dock-settings .dock-icon'))};});
  assert(Math.abs(x.glyph.width-5.7*96/25.4*icon)<.1);assert(Math.abs(x.font-4.8*96/25.4*font)<.1);assert(Math.abs(x.icon.width-6.3*96/25.4*icon)<.1);
  assert(x.field.width>0 && x.field.left>=0 && x.field.right<=width && x.glyph.left>=x.field.left && x.glyph.right<=x.field.right && x.input.width>80);
  assert(Math.abs(x.dock.height-15*96/25.4)<.1 && x.settings.width===x.dock.height && x.settings.right<width-76);
  await p.type('#superSearchInput','A');assert.equal(await p.$eval('#superSearchInput',e=>e.value),'A');await p.close();
 }
 console.log('Android CSS combinations retain usable search and fixed control geometry across narrow widths');
} finally {await b.close();}

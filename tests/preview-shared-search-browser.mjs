import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for(const theme of ['light','dark']) for(const [file,id,label] of [['super-app.html','superSearchInput','Super App'],['drawer.html','drawerSearchInput','App Drawer']]) {
  const p=await browser.newPage();await p.goto((process.env.PREVIEW_URL || 'http://127.0.0.1:4173/')+file+(theme==='dark'?'#dark':''),{waitUntil:'load'});
  const s=await p.evaluate(async(id)=>{await document.fonts.ready;const header=document.querySelector('.super-header'),input=document.getElementById(id),field=document.querySelector('.search-field');return {hidden:header.hidden,display:getComputedStyle(header).display,inputRects:input.getClientRects().length,iconDots:document.querySelectorAll('.search-icon circle').length,selected:document.querySelector('[aria-current]').getAttribute('aria-label'),shadow:getComputedStyle(field).boxShadow,font:getComputedStyle(input).fontFamily,icons:document.querySelectorAll('.dock-icon').length};},id);
  assert.equal(s.hidden,false);assert.notEqual(s.display,'none');assert.equal(s.inputRects,1);assert.equal(s.iconDots,33);assert.equal(s.selected,label);assert(s.shadow.includes('inset'));assert(s.font.includes('Doto'));assert.equal(s.icons,2);
  await p.type('#'+id,'Catatan');assert.equal(await p.$eval('#'+id,e=>e.value),'Catatan');await p.close();
 }
 console.log('Shared search input, dot icons, inset and theme on both screens');
} finally {await browser.close();}

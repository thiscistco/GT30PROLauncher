import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for(const theme of ['light','dark']) {
  const p=await browser.newPage();await p.goto((process.env.PREVIEW_URL || 'http://127.0.0.1:4173/')+'super-app.html'+(theme==='dark'?'#dark':''),{waitUntil:'load'});
  const s=await p.evaluate(async()=>{await document.fonts.ready;const header=document.querySelector('.super-header'),input=document.querySelector('#superSearchInput');return {hidden:header.hidden,display:getComputedStyle(header).display,inputRects:input.getClientRects().length,iconDots:document.querySelectorAll('.search-icon circle').length,selected:document.querySelector('[aria-current]').textContent};});
  assert.equal(s.hidden,true);assert.equal(s.display,'none');assert.equal(s.inputRects,0);assert.equal(s.iconDots,33);assert.equal(s.selected,'Super App');await p.close();
 }
 console.log('Shared search retained for future work but not visible or interactive in either theme');
} finally {await browser.close();}

import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try { for(const theme of ['light','dark']) for(const mode of ['super','drawer']) {
 const p=await browser.newPage();await p.goto((process.env.PREVIEW_URL||'http://127.0.0.1:4173/')+'super-app.html#'+theme+'-'+mode+'-idle',{waitUntil:'load'});
 let s=await p.evaluate(async()=>{await document.fonts.ready;const e=document.querySelector('#superSearchInput'),nav=document.querySelector('.page-switch');return {visible:e.getClientRects().length,circles:document.querySelectorAll('.search-icon circle').length,paths:document.querySelectorAll('.search-icon path').length,fontLoaded:document.fonts.check('700 18px Nunito'),active:[...nav.querySelectorAll('[aria-current]')].find(x=>x.getClientRects().length).getAttribute('aria-label'),shadow:getComputedStyle(document.querySelector('.search-field')).boxShadow,font:getComputedStyle(e).fontFamily,icons:[...nav.querySelectorAll('.dock-icon')].filter(x=>x.getClientRects().length).length};});
 assert.equal(s.visible,1);assert.equal(s.circles,1);assert.equal(s.paths,1);assert(s.fontLoaded);assert.equal(s.active,mode==='super'?'Super App':'App Drawer');assert(s.shadow.includes('inset'));assert(s.font.includes('Nunito'));assert.equal(s.icons,2);await p.type('#superSearchInput','Catatan');assert.equal(await p.$eval('#superSearchInput',e=>e.value),'Catatan');await p.close();
 } console.log('Shared rounded search and Nunito font on both modes and themes');
} finally {await browser.close();}

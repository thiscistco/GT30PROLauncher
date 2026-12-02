import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
try {
 for(const hash of ['', '#dark', '#light-super-idle', '#dark-super-idle', '#light-drawer-idle', '#dark-drawer-idle']) {
  const p=await browser.newPage();await p.goto((process.env.PREVIEW_URL||'http://127.0.0.1:4173/')+'super-app.html'+hash,{waitUntil:'load'});
  const s=await p.evaluate(()=>{const nav=document.querySelector('.page-switch'),rect=nav.getBoundingClientRect(),before=getComputedStyle(nav,'::before'),after=getComputedStyle(nav,'::after');return {offset:new DOMMatrix(before.transform).m41,dotOffset:new DOMMatrix(after.transform).m41,width:rect.width,items:[...nav.querySelectorAll('.page-switch-item')].filter(e=>e.getClientRects().length).map(e=>({label:e.getAttribute('aria-label'),selected:e.getAttribute('aria-current'),visibility:getComputedStyle(e.querySelector('.dock-icon')).visibility,href:e.getAttribute('href'),firstCircle:e.querySelector('circle').getAttribute('cx')}))};});
  const drawer=hash.includes('drawer');assert(Math.abs(s.offset-(drawer?s.width/2:0))<.05,JSON.stringify({hash,s}));assert.equal(s.offset,s.dotOffset);
  assert.deepEqual(s.items.map(x=>[x.label,x.selected,x.visibility,x.href]),drawer?[["Super App",null,"visible","open-super"],["App Drawer","page","hidden",null]]:[["Super App","page","hidden",null],["App Drawer",null,"visible","open-drawer"]],JSON.stringify({hash,s}));
  assert.deepEqual(s.items.map(x=>x.firstCircle),['0.777654','6.5'], 'swapped icon artwork remains in left/right positions');
  await p.close();
 }
 console.log('Default Super App knob is left; Drawer knob right, with destination icons visible');
}finally{await browser.close();}

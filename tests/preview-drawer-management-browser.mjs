import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
try{
 const p=await b.newPage();await p.setViewport({width:1100,height:1050});await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4183/');await p.click('#tabSuper');
 const f=await(await p.$('#superSharedFrame')).contentFrame();await f.waitForSelector('.drawer-preview-area');await f.$eval('#openAppDrawer',e=>e.click());await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);
 async function hold(selector){const frame=await p.$eval('#superSharedFrame',e=>e.getBoundingClientRect().toJSON());const r=await f.$eval(selector,e=>e.getBoundingClientRect().toJSON());const scale=frame.width/(await f.evaluate(()=>innerWidth));await p.mouse.move(frame.left+(r.left+r.width/2)*scale,frame.top+(r.top+r.height/2)*scale);await p.mouse.down();await new Promise(r=>setTimeout(r,650));await p.mouse.up();}
 async function choose(text){await f.evaluate(text=>{let b=[...document.querySelectorAll('.drawer-preview-dialog button')].find(x=>x.textContent===text);if(!b)throw Error('missing action '+text);b.click();},text);}
 const first='.drawer-preview-item:not([hidden])';let original=await f.$eval(first,e=>e.querySelector('.drawer-preview-label').textContent);
 await hold(first);assert(await f.$eval('.drawer-preview-dialog',e=>e.open),'hold opens management');assert(await f.$eval('.drawer-preview-dialog .dialog-close',e=>e.getAttribute('aria-label')),'Tutup','unlabeled close has accessible name');await p.keyboard.press('Escape');assert.equal(await f.$eval('.drawer-preview-dialog',e=>e.open),false,'escape dismisses dialog only');assert.equal(await p.$eval('#drawerPage',e=>e.hidden),false);await hold(first);
 for(const label of ['Ganti ikon','Ikon asli','Ganti nama','Tambah favorit','Sembunyikan','Uninstall · simulasi'])assert(await f.evaluate(x=>[...document.querySelectorAll('.drawer-preview-dialog button')].some(e=>e.textContent===x),label));
 await choose('Ganti nama');await f.$eval('.drawer-preview-dialog input',e=>e.value='Aaaa Contoh Baru');await choose('Simpan');assert.equal(await f.$eval(first,e=>e.querySelector('.drawer-preview-label').textContent),'Aaaa Contoh Baru');
 await hold(first);await choose('Tambah favorit');assert.equal(await f.$eval(first,e=>e.querySelector('.drawer-preview-favorite').hidden),false);
 await hold(first);await choose('Sembunyikan');assert.equal(await f.$$eval('.drawer-preview-item:not([hidden])',xs=>xs.some(e=>e.textContent.includes('Aaaa Contoh Baru'))),false);
 await f.$eval('.drawer-preview-folder',e=>e.click());assert.match(await f.$eval('.drawer-preview-dialog h2',e=>e.textContent),/tidak dikunci/);await choose('Aaaa Contoh Baru');await choose('Tampilkan kembali di App Drawer');assert.equal(await f.$eval(first,e=>e.querySelector('.drawer-preview-label').textContent),'Aaaa Contoh Baru');
 await hold(first);await choose('Uninstall · simulasi');assert.match(await f.$eval('.drawer-preview-dialog p',e=>e.textContent),/tidak dapat menghapus/);await f.$eval('.drawer-preview-dialog .dialog-close',e=>e.click());assert.notEqual(original,'Aaaa Contoh Baru');
 assert.equal(await f.$('.drawer-preview-pagination'),null);let before=await f.$eval('.drawer-preview-area',e=>e.dataset.page);await f.focus('.drawer-preview-grid');await p.keyboard.press('ArrowLeft');assert.notEqual(await f.$eval('.drawer-preview-area',e=>e.dataset.page),before);
 console.log('Preview hold menu, rename, favorite, hide/restore, safe uninstall simulation and keyboard paging OK');
}finally{await b.close();}

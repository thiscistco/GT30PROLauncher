import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox'],headless:true});
try {
 const p=await browser.newPage();await p.setViewport({width:1000,height:950});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.goto(pathToFileURL(resolve('preview/index.html')).href);await p.evaluate(()=>{for(const key of ['gt30_super_sort_v2','gt30_super_counts_v2','gt30_super_example_v1','gt30_drawer_sort_v1'])localStorage.removeItem(key)});await p.reload();await p.click('#tabSuper');
 assert.equal(await p.$('#superAddApp'),null);assert(await p.$('#superSort'));
 assert.equal(await p.$eval('#dockDeviceSettings',e=>e.getAttribute('aria-label')),'Setelan Super App');
 await p.click('#dockDeviceSettings');assert(!(await p.$eval('#previewSettings',e=>e.hidden)));await p.click('#superBack');
 await p.$eval('#openClockModule',e=>e.click());await p.$eval('#clockBack',e=>e.click());
 await p.$eval('#openClockModule',e=>e.click());await p.$eval('#clockBack',e=>e.click());
 await p.$eval('#openNotesModule',e=>e.click());await p.$eval('#notesBack',e=>e.click());
 await p.click('#superSort');assert.equal(await p.$eval('#superSort',e=>e.dataset.mode),'frequent');assert.equal(await p.$('#superSortDialog'),null);
 let ids=await p.$$eval('#superGrid > *',xs=>xs.map(x=>x.id));assert.deepEqual(ids.slice(0,2),['openClockModule','openNotesModule']);
 await p.reload();await p.click('#tabSuper');ids=await p.$$eval('#superGrid > *',xs=>xs.map(x=>x.id));assert.deepEqual(ids.slice(0,2),['openClockModule','openNotesModule']);
 await p.click('#superSort');ids=await p.$$eval('#superGrid > *',xs=>xs.map(x=>x.id));assert.equal(ids[0],'openNotesModule');
 const r=await p.$eval('#superEmpty',e=>{let b=e.getBoundingClientRect();return {x:b.left+b.width/2,y:b.top+25}});
 await p.mouse.move(r.x,r.y);await p.mouse.down();await new Promise(r=>setTimeout(r,600));await p.mouse.up();assert(await p.$eval('#superManageDialog',e=>e.open));
 await p.click('#superPreviewAdd');assert(await p.$('#superExampleShortcut'));await p.click('#superPreviewEdit');await p.$eval('#superPreviewName',e=>e.value='');await p.type('#superPreviewName','Zebra');await p.click('#superPreviewSave');assert.equal(await p.$eval('#superExampleShortcut',e=>e.getAttribute('aria-label')),'Zebra');
 await p.$eval('#superManageDialog [data-close-dialog]',e=>e.click());await p.reload();await p.click('#tabSuper');assert.equal(await p.$eval('#superExampleShortcut',e=>e.getAttribute('aria-label')),'Zebra');
 await p.focus('#superEmpty');await p.keyboard.press('Enter');assert(await p.$eval('#superManageDialog',e=>e.open));await p.click('#superPreviewDelete');assert.equal(await p.$('#superExampleShortcut'),null);await p.$eval('#superManageDialog [data-close-dialog]',e=>e.click());
 // A moving pointer must not open the menu or suppress normal icon clicks.
 await p.mouse.move(r.x,r.y);await p.mouse.down();await p.mouse.move(r.x+35,r.y+35);await new Promise(r=>setTimeout(r,600));await p.mouse.up();assert(!(await p.$eval('#superManageDialog',e=>e.open)));
 await p.click('#dockDrawer');assert.equal(await p.$eval('#dockDeviceSettings',e=>e.getAttribute('aria-label')),'Pengaturan perangkat');await p.click('#dockDeviceSettings');assert.match(await p.$eval('#systemPanelTitle',e=>e.textContent),/Pengaturan perangkat/);
 console.log('Super App sort, persisted usage, hold/menu editing, gesture cancel and context-sensitive settings OK');
} finally {await browser.close();}

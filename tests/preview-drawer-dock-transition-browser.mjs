import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';import {resolve} from 'node:path';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox'],headless:true});
try {
 for(const width of [320,380,800]) for(const dark of [false,true]) {
  const p=await b.newPage();await p.setViewport({width,height:950});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.goto(pathToFileURL(resolve('preview/index.html')).href);await p.click('#tabSuper');
  if(dark) await p.evaluate(()=>{document.querySelector('#superPage').dataset.theme='dark';document.querySelector('#drawerPage').dataset.theme='dark';});
  await p.click('#dockDrawer');
  const state=await p.evaluate(()=>{const r=s=>document.querySelector(s).getBoundingClientRect(), v=s=>getComputedStyle(document.querySelector(s));return {drawer:!document.querySelector('#drawerPage').hidden,super:document.querySelector('#superPage').hidden,dock:v('#superDock').display,back:r('#drawerBack').toJSON(),icon:r('#drawerIcon').toJSON(),search:r('#drawerSearch').toJSON(),favorite:document.querySelector('#drawerFavorite'),sort:r('#drawerSort').toJSON(),color:v('#drawerIcon').color,arrow:v('#drawerBack').color,pressed:document.querySelector('#dockDrawer').getAttribute('aria-pressed'),animations:document.querySelector('#drawerPage').getAnimations().length}});
  assert(state.drawer&&state.super&&state.dock!=='none');assert.equal(state.pressed,'true');assert.equal(state.color,state.arrow);assert(Math.abs(state.back.width-state.icon.width)<.1);assert(state.search.width>0 && state.search.left>=state.icon.right-.1 && state.sort.left>=state.search.right-.1 && state.favorite===null);assert.equal(state.animations,0);
  await p.click('#appVoiceFab');assert(!(await p.$eval('#voiceReview',e=>e.hidden)));assert.notEqual(await p.$eval('#superDock',e=>getComputedStyle(e).display),'none');await p.click('#voiceCancel');
  await p.click('#dockSuper');assert(await p.$eval('#drawerPage',e=>e.hidden));assert(!(await p.$eval('#superPage',e=>e.hidden)));assert.equal(await p.$eval('#dockSuper',e=>e.getAttribute('aria-pressed')),'true');
  await p.click('#dockDrawer');await p.click('#dockDeviceSettings');assert(!(await p.$eval('#systemPanelPreview',e=>e.hidden)));await p.click('#systemPanelBack');assert(!(await p.$eval('#drawerPage',e=>e.hidden)));
  await p.click('#drawerBack');assert(!(await p.$eval('#superPage',e=>e.hidden)));
  await p.close();
 }
 const p=await b.newPage();await p.setViewport({width:800,height:950});await p.goto(pathToFileURL(resolve('preview/index.html')).href);await p.click('#tabSuper');
 await p.$eval('#dockDrawer',e=>e.click());let a=await p.$eval('#drawerPage',e=>e.getAnimations().map(a=>a.effect.getTiming().duration));assert(a.includes(220));
 await p.$eval('#dockSuper',e=>e.click());a=await p.$eval('#superPage',e=>e.getAnimations().map(a=>a.effect.getTiming().duration));assert(a.includes(220));
 await p.$eval('#dockDrawer',e=>e.click());assert(!(await p.$eval('#drawerPage',e=>e.hidden)));await p.close();
 console.log('Drawer header, dock, themes, reverse navigation, interruptions and reduced motion OK');
} finally {await b.close();}

import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
const base=process.env.PREVIEW_URL||'http://127.0.0.1:4173/';
const near=(a,b,t=.3)=>assert(Math.abs(a-b)<t,`${a} != ${b}`);
try {
 for(const theme of ['light','dark']) {
  const p=await b.newPage();await p.setViewport({width:1280,height:1000});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.goto(base,{waitUntil:'load'});await p.evaluate(()=>{localStorage.removeItem('gt30-shared-icon-size');localStorage.removeItem('gt30-shared-font-size')});await p.reload({waitUntil:'load'});await p.click('#tabSuper');
  await p.evaluate(t=>{document.querySelector('#superPage').dataset.theme=t;document.querySelector('#drawerPage').dataset.theme=t;},theme);
  const f=await(await p.$('#superSharedFrame')).contentFrame();await f.waitForFunction(t=>location.hash.startsWith('#'+t),{},theme);
  const read=()=>f.evaluate(()=>{let r=e=>e.getBoundingClientRect().toJSON(),search=document.querySelector('.search-field'),input=document.querySelector('#superSearchInput'),nav=document.querySelector('.page-switch');return {search:r(search),nav:r(nav),font:parseFloat(getComputedStyle(input).fontSize),icon:parseFloat(getComputedStyle(document.querySelector('.search-icon')).width),dockIcon:parseFloat(getComputedStyle(document.querySelector('.dock-icon')).width)};});
  let initial=await read();
  await f.evaluate(()=>document.querySelector('#openSettings').click());await p.waitForFunction(()=>!document.querySelector('#previewSettings').hidden);
  for(const [icon,iscale] of [['small',.8],['medium',1],['large',1.2]]) for(const [font,fscale] of [['small',.8],['medium',1],['large',1.2]]) {
   await p.select('#settingsIconSize',icon);await p.select('#settingsFontSize',font);
   await p.click('#systemPanelBack');await p.waitForFunction(()=>document.querySelector('#systemPanelPreview').hidden);
   let a=await read();near(a.icon,initial.icon*iscale);near(a.dockIcon,initial.dockIcon*iscale);near(a.font,initial.font*fscale);near(a.search.width,initial.search.width);near(a.search.height,initial.search.height);near(a.search.top,initial.search.top);near(a.nav.width,initial.nav.width);near(a.nav.bottom,initial.nav.bottom);
   let v=await p.evaluate(()=>({icon:parseFloat(getComputedStyle(document.querySelector('.voice-shared-icon')).width),button:parseFloat(getComputedStyle(document.querySelector('#appVoiceFab')).width)}));
   near(v.icon,40*iscale);near(v.button,76);
   await f.evaluate(()=>document.querySelector('#openSettings').click());await p.waitForFunction(()=>!document.querySelector('#previewSettings').hidden);
  }
  await p.select('#settingsIconSize','large');await p.select('#settingsFontSize','small');await p.click('#systemPanelBack');await p.waitForFunction(()=>document.querySelector('#systemPanelPreview').hidden);
  await p.$eval('#appVoiceFab',e=>e.scrollIntoView({block:'center'}));await p.click('#appVoiceFab');let voice=await p.evaluate(()=>({icon:parseFloat(getComputedStyle(document.querySelector('.voice-review-wave i')).width),font:parseFloat(getComputedStyle(document.querySelector('#voiceTranscript')).fontSize),button:parseFloat(getComputedStyle(document.querySelector('#voiceApprove')).width)}));near(voice.icon,48);near(voice.font,14.4);near(voice.button,76);await p.click('#voiceCancel');
  await f.evaluate(()=>document.querySelector('#openAppDrawer').click());await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);let drawer=await read();near(drawer.icon,initial.icon*1.2);near(drawer.font,initial.font*.8);
  await p.reload({waitUntil:'load'});await p.click('#tabSuper');const f2=await(await p.$('#superSharedFrame')).contentFrame();await f2.waitForFunction(()=>document.documentElement.dataset.iconSize==='large');let restored=await f2.evaluate(()=>({icon:document.documentElement.dataset.iconSize,font:document.documentElement.dataset.fontSize}));assert.deepEqual(restored,{icon:'large',font:'small'});
  await p.click('#tabHome');await p.click('#homeDate');await p.$eval('#appVoiceFab',e=>e.scrollIntoView({block:'center'}));await p.click('#appVoiceFab');let legacy=await p.evaluate(()=>({font:getComputedStyle(document.querySelector('#voiceTranscript')).fontFamily,icon:parseFloat(getComputedStyle(document.querySelector('.voice-review-wave i')).width)}));assert.match(legacy.font,/Doto/);assert(legacy.icon<30);await p.close();
 }
 console.log('Independent size preferences persist and apply to both pages and voice, not legacy modules; hit targets unchanged');
} finally {await b.close();}

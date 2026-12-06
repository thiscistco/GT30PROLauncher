import assert from 'node:assert/strict';
import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage'],headless:true});
const base=process.env.PREVIEW_URL||'http://127.0.0.1:4173/';
const near=(a,b,t=.5)=>assert(Math.abs(a-b)<t,`${a} != ${b}`);
try {
 for(const theme of ['light','dark']) for(const width of [320,1280]) {
  const p=await b.newPage();await p.setViewport({width,height:1100});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
  await p.goto(base,{waitUntil:'load'});await p.evaluate(()=>{['button','icon','font'].forEach(k=>localStorage.removeItem('gt30-shared-'+k+'-size'))});await p.reload({waitUntil:'load'});await p.click('#tabSuper');
  await p.evaluate(t=>{document.querySelector('#superPage').dataset.theme=t;document.querySelector('#drawerPage').dataset.theme=t;},theme);
  let f=await(await p.$('#superSharedFrame')).contentFrame();await f.waitForFunction(t=>location.hash.startsWith('#'+t),{},theme);
  const read=()=>p.evaluate(()=>{let r=e=>e.getBoundingClientRect().toJSON(), fr=document.querySelector('#superSharedFrame'),d=fr.contentDocument,frame=r(fr),factor=frame.width/fr.offsetWidth,rect=el=>{let v=r(el);return {x:frame.x+v.x*factor,y:frame.y+v.y*factor,w:v.width*factor,h:v.height*factor};};const search=rect(d.querySelector('.search-field')),nav=rect(d.querySelector('.page-switch')),settings=rect(d.querySelector('.dock-settings')),v=r(document.querySelector('#appVoiceFab')),voice={x:v.x,y:v.y,w:v.width,h:v.height};return {search,nav,settings,voice,font:parseFloat(getComputedStyle(d.querySelector('#superSearchInput')).fontSize),icon:parseFloat(getComputedStyle(d.querySelector('.search-icon')).width),dockIcon:rect(d.querySelector('.dock-settings .dock-icon'))};});
  const mid=x=>[x.x+x.w/2,x.y+x.h/2],initial=await read();
  await f.evaluate(()=>document.querySelector('#openSettings').click());await p.waitForFunction(()=>!document.querySelector('#previewSettings').hidden);
  assert.equal(await p.$('#settingsIconSize'),null);assert.equal(await p.$('#settingsFontSize'),null);
  for(const [size,scale] of [['small',.8],['medium',1],['large',1.1]]) {
   await p.select('#settingsButtonSize',size);await p.click('#systemPanelBack');await p.waitForFunction(()=>document.querySelector('#systemPanelPreview').hidden);let a=await read();
   for(const key of ['voice']) {let x=mid(a[key]),z=mid(initial[key]);near(x[0],z[0]);near(x[1],z[1]);}
   // The search bar keeps fixed 5 mm screen-side margins in every size.
   const margins=await f.evaluate(()=>{const mm=96/25.4;const field=document.querySelector('.search-field').getBoundingClientRect();return {left:field.left,right:innerWidth-field.right,mm};});
   near(margins.left,5*margins.mm,.75);near(margins.right,5*margins.mm,.75);
   const group=x=>[(x.nav.x+x.settings.x+x.settings.w)/2,(x.nav.y+x.nav.h/2)];
   near(group(a)[0],group(initial)[0]);near(group(a)[1],group(initial)[1]);
   near(a.settings.x-(a.nav.x+a.nav.w),(initial.settings.x-(initial.nav.x+initial.nav.w))*scale);
   for(const key of ['nav','settings','voice']) {near(a[key].w,initial[key].w*scale);near(a[key].h,initial[key].h*scale);}
   near(a.search.h,initial.search.h*scale);near(a.font,initial.font*scale);near(a.icon,initial.icon*scale);near(a.dockIcon.w,initial.dockIcon.w*scale);assert(a.settings.x+a.settings.w<a.voice.x,'settings must not collide with voice'); assert(a.nav.x+a.nav.w<=a.settings.x,'switch must not collide with settings');
   await f.evaluate(()=>document.querySelector('#openSettings').click());await p.waitForFunction(()=>!document.querySelector('#previewSettings').hidden);
  }
  await p.select('#settingsButtonSize','large');await p.click('#systemPanelBack');await p.waitForFunction(()=>document.querySelector('#systemPanelPreview').hidden);
  await p.$eval('#appVoiceFab',e=>e.scrollIntoView({block:'center'}));await p.click('#appVoiceFab');await p.waitForFunction(()=>!document.querySelector('#voiceReview').hidden);let voice=await p.evaluate(()=>({icon:parseFloat(getComputedStyle(document.querySelector('#appVoiceFab .voice-shared-icon')).width),font:parseFloat(getComputedStyle(document.querySelector('#voiceTranscript')).fontSize),button:parseFloat(getComputedStyle(document.querySelector('#voiceApprove')).width)}));near(voice.icon,44);near(voice.font,19.8);near(voice.button,83.6);await p.click('#voiceCancel');
  await f.evaluate(()=>document.querySelector('#openAppDrawer').click());await p.waitForFunction(()=>!document.querySelector('#drawerPage').hidden);near((await read()).voice.w,initial.voice.w*1.1);
  await p.reload({waitUntil:'load'});await p.click('#tabSuper');f=await(await p.$('#superSharedFrame')).contentFrame();await f.waitForFunction(()=>document.documentElement.dataset.buttonSize==='large');assert.equal(await p.$eval('#settingsButtonSize',e=>e.value),'large');await p.close();
 }
 console.log('Unified size scales buttons, icon and font together while preserving the dock group center and proportional gap in both themes and modes');
} finally {await b.close();}

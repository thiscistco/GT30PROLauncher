import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const b=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox']});
try {
 for(const edge of ['bottom','top']) {
  const p=await b.newPage();await p.setViewport({width:1100,height:950});await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});
  await p.focus('#appVoiceFab');await p.keyboard.down('Alt');await p.keyboard.press(edge==='top'?'ArrowUp':'ArrowDown');await p.keyboard.up('Alt');
  const data=await p.evaluate(()=>{let fab=document.querySelector('#appVoiceFab'),panel=document.querySelector('#voiceReview'),yes=document.querySelector('#voiceApprove'),no=document.querySelector('#voiceCancel'),wave=panel.querySelector('.voice-review-wave');fab.click();let parts=[panel,yes,wave].map(x=>x.getAnimations()[0]);parts.forEach(a=>a.pause());let geom=t=>{parts.forEach(a=>a.currentTime=t);let rect=e=>e.getBoundingClientRect().toJSON();return {fab:rect(fab),yes:rect(yes),no:rect(no),wave:rect(wave)}};return {a:geom(0),b:geom(160),c:geom(320),direction:panel.dataset.direction};});
  assert.equal(data.direction,edge==='top'?'down':'up');let a=data.a,bm=data.b,c=data.c;
  assert(Math.abs(a.yes.top-a.no.top)<.6 && Math.abs(a.no.top-a.fab.top)<.6,JSON.stringify(data));
  assert(Math.abs(a.no.top-bm.no.top)<.1 && Math.abs(bm.no.top-c.no.top)<.1,JSON.stringify(data));
  if(edge==='bottom')assert(a.yes.top>bm.yes.top && bm.yes.top>c.yes.top);else assert(a.yes.top<bm.yes.top && bm.yes.top<c.yes.top);
  assert(Math.abs(c.wave.top-(c.no.top+c.yes.top)/2)<.6,JSON.stringify(data));await p.close();
 }
 console.log('Check overlays the anchored cross, then check and wave expand inward in both directions');
} finally {await b.close();}

import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
const near=(a,b,t=.8)=>assert(Math.abs(a-b)<t,`${a} != ${b}`);
try {
 for(const edge of ['left','right','top','bottom']){
  const p=await browser.newPage();await p.setViewport({width:1100,height:1050});await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/');
  await p.focus('#appVoiceFab');await p.keyboard.down('Alt');await p.keyboard.press(({left:'ArrowLeft',right:'ArrowRight',top:'ArrowUp',bottom:'ArrowDown'})[edge]);await p.keyboard.up('Alt');
  const g=await p.evaluate(()=>{
   let fab=document.querySelector('#appVoiceFab'),panel=document.querySelector('#voiceReview'),yes=document.querySelector('#voiceApprove'),no=document.querySelector('#voiceCancel'),wave=panel.querySelector('.voice-review-wave'),box=document.querySelector('#voiceTranscript');
   fab.click();let a=[panel,yes,no,wave,box].map(e=>e.getAnimations()[0]),lift=panel.getAnimations()[1];a.forEach(x=>x.pause());lift.pause();
   const sample=t=>{a.forEach((x,i)=>x.currentTime=i===4?t:Math.min(320,t));lift.currentTime=t;let r=e=>e.getBoundingClientRect().toJSON();return {fab:r(fab),panel:r(panel),yes:r(yes),no:r(no),wave:r(wave),box:r(box),disabled:yes.disabled};};
   return {a:sample(0),b:sample(160),c:sample(320),d:sample(480),e:sample(640),side:box.dataset.side};
  });
  near(g.a.yes.left,g.a.fab.left);near(g.a.no.left,g.a.fab.left);assert(g.a.disabled);
  assert(Math.abs(g.a.no.left-g.b.no.left)>0.1 && Math.abs(g.b.no.left-g.c.no.left)>0.1,JSON.stringify(g));
  near(g.c.yes.top,g.c.no.top);assert(g.c.no.right<g.c.wave.left && g.c.wave.right<g.c.yes.left);
  near(g.c.wave.left,(g.c.yes.left+g.c.no.left)/2);near(g.e.no.left-g.e.box.left,g.e.box.right-g.e.yes.right);near(g.a.box.height,0);near(g.c.box.height,0);
  assert(g.d.box.height>0 && g.d.box.height<g.e.box.height);assert(g.d.box.top>g.e.box.top);near(g.d.box.bottom,g.e.box.bottom);
  near(g.e.no.top,g.e.yes.top);near(g.e.wave.top,g.e.yes.top);
  if(edge!=='top'){assert(g.e.panel.top<g.c.panel.top);near(g.e.yes.top-g.e.box.top,g.c.box.bottom-g.c.yes.bottom);}else near(g.e.panel.top,g.c.panel.top);
  assert.equal(g.side,edge==='top'?'below':'above');await p.close();
 }
 // A fast tap on the overlapping controls must cancel, never approve.
 const p=await browser.newPage();await p.setViewport({width:1100,height:1050});
 await p.evaluateOnNewDocument(()=>{window.instances=[];window.SpeechRecognition=class {constructor(){instances.push(this)}start(){}abort(){this.aborted=true}}});
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/');
 const at=await p.evaluate(()=>{let fab=document.querySelector('#appVoiceFab'),r=fab.getBoundingClientRect();fab.click();for(let e of [document.querySelector('#voiceApprove'),document.querySelector('#voiceCancel')])e.getAnimations()[0].pause();return {x:r.left+r.width/2,y:r.top+r.height/2}});
 await p.mouse.click(at.x,at.y);assert(await p.evaluate(()=>instances[0].aborted));await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);await p.close();
 console.log('Cross slides left, field rises, controls adapt at all edges, and early tap cancels');
}finally{await browser.close();}

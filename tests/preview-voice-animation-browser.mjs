import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
const near=(a,b,t=.8)=>assert(Math.abs(a-b)<t,`${a} != ${b}`);
try {
 for(const edge of ['default','left','right','top','bottom'])for(const size of ['small','medium','large'])for(const zoom of [.5,1]){
  const p=await browser.newPage();await p.setViewport({width:1100,height:1050});await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/');
  await p.evaluate(({size,zoom})=>{document.querySelector('.screen').dataset.buttonSize=size;document.documentElement.style.setProperty('--preview-zoom',zoom);},{size,zoom});
  if(edge!=='default'){await p.focus('#appVoiceFab');await p.keyboard.down('Alt');await p.keyboard.press(({left:'ArrowLeft',right:'ArrowRight',top:'ArrowUp',bottom:'ArrowDown'})[edge]);await p.keyboard.up('Alt');}
  const g=await p.evaluate(()=>{
   let fab=document.querySelector('#appVoiceFab'),panel=document.querySelector('#voiceReview'),yes=document.querySelector('#voiceApprove'),no=document.querySelector('#voiceCancel'),box=document.querySelector('#voiceTranscript'),frame=document.querySelector('#voiceReviewFrame'),face=document.querySelector('#voiceReviewFace'),mouth=document.querySelector('#voiceReviewMouth');
   fab.click();let a=[panel,yes,no,box].map(e=>e.getAnimations()[0]),lift=panel.getAnimations()[1];a.forEach(x=>x.pause());lift.pause();let fa=frame.getAnimations()[0],ma=face.getAnimations()[0];fa.pause();ma.pause();
   const sample=t=>{a.forEach((x,i)=>x.currentTime=i===3?t:Math.min(320,t));lift.currentTime=t;fa.currentTime=Math.min(320,t);ma.currentTime=t;let r=e=>e.getBoundingClientRect().toJSON();return {fab:r(fab),panel:r(panel),yes:r(yes),no:r(no),box:r(box),frame:r(frame),mouth:r(mouth),face:r(face),screen:r(document.querySelector('.screen')),textPadding:parseFloat(getComputedStyle(box).paddingTop),boxOpacity:getComputedStyle(box).opacity,textMouthHidden:document.querySelector('#voiceReviewTextMouth').hidden,disabled:yes.disabled};};
   return {a:sample(0),b:sample(160),c:sample(320),d:sample(480),e:sample(640),f:sample(800),side:box.dataset.side,scale:document.querySelector('.screen').getBoundingClientRect().width/document.querySelector('.screen').offsetWidth};
  });
  near(g.a.yes.left,g.a.fab.left);near(g.a.yes.top,g.a.fab.top);near(g.a.no.left,g.a.fab.left);near(g.a.no.top,g.a.fab.top);assert(g.a.disabled);
  // Green never leaves the voice anchor; red converges from it.
  for(const stage of [g.b,g.c]){near(stage.yes.left,g.a.yes.left,.05);near(stage.yes.top,g.a.yes.top,.05);}
  assert(Math.hypot(g.a.no.left-g.b.no.left,g.a.no.top-g.b.no.top)>.1 && Math.hypot(g.b.no.left-g.c.no.left,g.b.no.top-g.c.no.top)>.1,JSON.stringify(g));
  for(const s of [g.a,g.b,g.c,g.d,g.e]){
   let inset=Math.round(Math.min(3,s.no.width/g.scale*.08))*g.scale;
   near(s.frame.left,Math.min(s.no.left,s.yes.left)+inset,1);near(s.frame.right,Math.max(s.no.right,s.yes.right)-inset,1);
   near(s.frame.top,Math.min(s.no.top,s.yes.top)+inset,1);near(s.frame.bottom,Math.max(s.no.bottom,s.yes.bottom)-inset,1);
   if(g.side==='above')near(s.face.bottom,s.frame.bottom,1);else near(s.face.top,s.frame.top,1);assert(s.box.height<=1 && s.boxOpacity==='0' && s.textMouthHidden,'no text surface is reserved above the eye frame');
  }
  near(g.a.mouth.height,0,.1);near(g.c.mouth.height,0,.1);assert(g.d.mouth.height>0 && g.d.mouth.height<g.e.mouth.height);
  near(g.e.mouth.left+g.e.mouth.width/2,(g.e.no.left+g.e.no.width/2+g.e.yes.left+g.e.yes.width/2)/2,1);
  near(g.e.mouth.width,g.e.no.width*.46,1);near(g.e.mouth.height,g.e.no.width*.24,1);
  near(g.e.frame.bottom-g.e.mouth.bottom,g.e.screen.width*2.5/70.66972,1);
  near(g.e.box.top,g.e.frame.bottom,2);assert(g.e.mouth.top>=g.e.frame.top-1 && g.e.mouth.bottom<=g.e.frame.bottom+1);
  if(edge==='top'||edge==='bottom')assert(g.c.frame.height>g.a.frame.height+1);
  else assert(g.c.frame.width>g.a.frame.width+1);
  if(edge==='left'){near(g.c.yes.top,g.c.no.top);assert(g.c.yes.right<g.c.no.left);}
  else if(edge==='right'||edge==='default'){near(g.c.yes.top,g.c.no.top);assert(g.c.no.right<g.c.yes.left);}
  else{near(g.c.no.left,g.c.yes.left,1);assert(Math.abs(g.c.no.top-g.c.yes.top)>=g.c.no.height-1);}
  for(const s of [g.c,g.e]){
   const visual=Math.min(7*g.scale,s.no.width*.18),frameInset=Math.round(Math.min(3,s.no.width/g.scale*.08))*g.scale;
   const topGap=Math.min(s.no.top,s.yes.top)+visual-s.frame.top;
   const leftGap=Math.min(s.no.left,s.yes.left)+visual-s.frame.left;
   const rightGap=s.frame.right-(Math.max(s.no.right,s.yes.right)-visual);
   const bottomGap=s.frame.bottom-(Math.max(s.no.bottom,s.yes.bottom)-visual);
   near(leftGap,topGap,1);near(rightGap,topGap,1);near(bottomGap,topGap,1);
   near(s.no.left-s.screen.left,s.screen.right-s.yes.right,1);
  }
  for(const s of [g.a,g.c,g.d,g.e])assert(s.box.height<=1 && s.boxOpacity==='0' && s.textMouthHidden);
  if(edge!=='top'&&edge!=='bottom')near(g.e.no.top,g.e.yes.top);
  near(g.e.panel.top,g.f.panel.top,.1);if(edge==='top')assert(g.e.yes.top>=g.c.yes.top-.8);
  assert.equal(g.side,edge==='top'?'below':'above');assert.equal(await p.$('.voice-review-wave'),null);await p.close();
 }
 // A fast tap on the overlapping controls must cancel, never approve.
 const p=await browser.newPage();await p.setViewport({width:1100,height:1050});
 await p.evaluateOnNewDocument(()=>{window.instances=[];window.SpeechRecognition=class {constructor(){instances.push(this)}start(){}abort(){this.aborted=true}}});
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/');
 const at=await p.evaluate(()=>{let fab=document.querySelector('#appVoiceFab'),r=fab.getBoundingClientRect();fab.click();for(let e of [document.querySelector('#voiceApprove'),document.querySelector('#voiceCancel')])e.getAnimations()[0].pause();return {x:r.left+r.width/2,y:r.top+r.height/2}});
 await p.mouse.click(at.x,at.y);assert(await p.evaluate(()=>instances[0].aborted));await p.waitForFunction(()=>document.querySelector('#voiceReview').hidden);await p.close();
 console.log('Green stays on the voice anchor, red mirrors and converges, eye frame reveals without a text surface, controls adapt at all edges, and early tap cancels');
}finally{await browser.close();}

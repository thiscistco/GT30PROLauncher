import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
const near=(a,b,t=.35)=>assert(Math.abs(a-b)<t,`${a} != ${b}`);
try {for(const theme of ['light','dark']) for(const size of ['small','medium','large']) for(const zoom of [.5,1]) for(const viewportWidth of [320,1100]) for(const edge of ['left','right','top','bottom']) {
 const p=await browser.newPage();await p.setViewport({width:viewportWidth,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});
 await p.evaluate(({theme,size,zoom})=>{document.querySelector('#superPage').dataset.theme=theme;document.querySelector('.stage .screen').dataset.buttonSize=size;document.documentElement.style.setProperty('--preview-zoom',zoom);},{theme,size,zoom});
 await p.focus('#appVoiceFab');await p.keyboard.down('Alt');await p.keyboard.press(({left:'ArrowLeft',right:'ArrowRight',top:'ArrowUp',bottom:'ArrowDown'})[edge]);await p.keyboard.up('Alt');
 const g=await p.evaluate(()=>{let fab=document.querySelector('#appVoiceFab');fab.click();const read=s=>{let e=document.querySelector(s),r=e.getBoundingClientRect();return {r:r.toJSON(),under:getComputedStyle(e,'::before').content,plate:getComputedStyle(e,'::after').boxShadow,shadow:getComputedStyle(e).boxShadow};};let text=document.querySelector('#voiceTranscript'),panel=document.querySelector('#voiceReview');return {fab:read('#appVoiceFab'),cross:read('#voiceCancel'),yes:read('#voiceApprove'),panel:panel.getBoundingClientRect().toJSON(),screen:document.querySelector('.screen').getBoundingClientRect().toJSON(),scale:document.querySelector('.screen').getBoundingClientRect().width/document.querySelector('.screen').offsetWidth,text:text.getBoundingClientRect().toJSON(),textBackground:getComputedStyle(text).backgroundColor,textShadow:getComputedStyle(text).boxShadow,mouth:read('#voiceReviewMouth'),mouthBase:getComputedStyle(document.querySelector('#voiceReviewMouth')).backgroundColor,eyeColors:['#voiceCancel','#voiceApprove'].map(s=>getComputedStyle(document.querySelector(s)).color),mouthInner:read('#voiceReviewMouth .voice-mouth-inner'),mouthInnerColor:getComputedStyle(document.querySelector('#voiceReviewMouth .voice-mouth-inner')).backgroundColor,frame:read('#voiceReviewFrame'),textPadding:parseFloat(getComputedStyle(text).paddingTop),line:parseFloat(getComputedStyle(text).lineHeight),mouthHidden:document.querySelector('#voiceReviewMouth').getAttribute('aria-hidden'),mouthPointer:getComputedStyle(document.querySelector('#voiceReviewMouth')).pointerEvents,side:text.dataset.side,down:panel.dataset.direction==='down'};});
 near(g.fab.r.width,g.cross.r.width);near(g.fab.r.width,g.yes.r.width);
 let margin=g.screen.width*2.5/70.66972, frameMargin=g.screen.width*5/70.66972, controlMargin=g.screen.width*5/70.66972, visualInset=Math.min(7*g.scale, g.cross.r.width*.18);
 near(g.text.left-g.screen.left,margin,.8);near(g.screen.right-g.text.right,margin,.8);
 near(g.frame.r.left-g.screen.left,frameMargin,.8);near(g.screen.right-g.frame.r.right,frameMargin,.8);
 assert(g.screen.bottom-g.text.bottom>=margin-.8);if(edge==='bottom')near(g.screen.bottom-g.frame.r.bottom,frameMargin,.8);
 near(g.cross.r.left+visualInset-g.frame.r.left,controlMargin,.8);
 let gap=4*g.fab.r.width/76, desired=g.fab.r.left+g.fab.r.width/2, minimum=g.cross.r.left+g.cross.r.width*1.5+gap, maximum=g.frame.r.right-gap-g.yes.r.width/2;
 let expected=Math.max(minimum,Math.min(maximum,desired));near(g.yes.r.left+g.yes.r.width/2,expected,.8);
 // Large buttons at the right may use the safe fallback instead of exact alignment.
 if(edge!=='left' && desired<=maximum)near(g.yes.r.left+g.yes.r.width/2,desired,.8);
 if(g.side==='above')near(g.text.bottom,g.frame.r.top,.8);else near(g.text.top,g.frame.r.bottom,.8);
 assert.notEqual(g.fab.under,'none');assert.equal(g.cross.under,'none');assert(!g.cross.plate.includes('inset'));assert(!g.yes.shadow.includes('inset'));
 assert.equal(g.mouthHidden,null);assert.equal(await p.$('#voiceMouthEditor'),null);assert.equal(g.mouthPointer,'none');assert.equal(g.mouthBase,theme==='dark'?'rgb(34, 38, 43)':'rgb(211, 215, 223)');assert(g.mouthInner.shadow.includes('inset'));assert.equal(g.mouthInnerColor,'rgb(0, 0, 0)');assert.deepEqual(g.eyeColors,theme==='dark'?['rgb(168, 94, 98)','rgb(100, 149, 109)']:['rgb(128, 60, 64)','rgb(53, 93, 64)']);
 near(g.mouth.r.left+g.mouth.r.width/2,(g.cross.r.left+g.cross.r.width/2+g.yes.r.left+g.yes.r.width/2)/2,.8);
 assert(g.mouth.r.width<=g.cross.r.width*.46+1 && g.mouth.r.height<=g.cross.r.width*.24+1,'mouth is compact inside the eye frame');
 near(g.frame.r.bottom-g.mouth.r.bottom,g.screen.width*2.5/70.66972,.8);
 let lipGap=Math.min(g.screen.width*2.5/70.66972,g.cross.r.width*.24/3,g.mouth.r.width/2,g.mouth.r.height/2);
 near(g.mouthInner.r.width,g.mouth.r.width-2*lipGap,.8);near(g.mouthInner.r.height,g.mouth.r.height-2*lipGap,.8);assert(g.mouth.r.bottom<=g.frame.r.bottom+1);
 assert(g.cross.r.left<g.yes.r.left);assert(g.text.left<=g.panel.left+.8 && g.text.right>=g.panel.right-.8);
 assert.equal(g.textBackground,'rgba(0, 0, 0, 0)');assert.equal(g.textShadow,'none');
 assert.equal(await p.$('.voice-review-wave'),null);if(edge==='top')assert(g.down);if(edge==='bottom')assert(!g.down);
 await p.close();
}
// Default unmoved floating button: the panel is also aligned to the lower margin.
{
 const p=await browser.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});await p.evaluate(()=>document.querySelector('#appVoiceFab').click());
 const g=await p.evaluate(()=>{let s=document.querySelector('.screen').getBoundingClientRect(),t=document.querySelector('#voiceTranscript').getBoundingClientRect(),fr=document.querySelector('#voiceReviewFrame').getBoundingClientRect(),f=document.querySelector('#appVoiceFab').getBoundingClientRect(),y=document.querySelector('#voiceApprove').getBoundingClientRect();return {voiceCenter:f.left+f.width/2,yesCenter:y.left+y.width/2,left:t.left-s.left,right:s.right-t.right,bottom:s.bottom-t.bottom,frameBottom:s.bottom-fr.bottom,margin:s.width*2.5/70.66972,frameMargin:s.width*5/70.66972}});
 near(g.left,g.margin,.8);near(g.right,g.margin,.8);near(g.frameBottom,g.frameMargin,.8);near(g.voiceCenter,g.yesCenter,.8);await p.close();
}
console.log('5mm eye-frame margins, 2.5mm text margins, check alignment and 5mm control inset across edges, sizes, zoom, widths and themes');}finally{await browser.close();}

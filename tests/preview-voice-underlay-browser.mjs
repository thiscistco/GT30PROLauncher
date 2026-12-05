import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
const near=(a,b,t=.35)=>assert(Math.abs(a-b)<t,`${a} != ${b}`);
try {for(const theme of ['light','dark']) for(const size of ['small','medium','large']) for(const zoom of [.5,1]) for(const viewportWidth of [320,1100]) for(const edge of ['left','right','top','bottom']) {
 const p=await browser.newPage();await p.setViewport({width:viewportWidth,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});
 await p.evaluate(({theme,size,zoom})=>{document.querySelector('#superPage').dataset.theme=theme;document.querySelector('.stage .screen').dataset.buttonSize=size;document.documentElement.style.setProperty('--preview-zoom',zoom);},{theme,size,zoom});
 await p.focus('#appVoiceFab');await p.keyboard.down('Alt');await p.keyboard.press(({left:'ArrowLeft',right:'ArrowRight',top:'ArrowUp',bottom:'ArrowDown'})[edge]);await p.keyboard.up('Alt');
 const g=await p.evaluate(()=>{let fab=document.querySelector('#appVoiceFab');fab.click();const read=s=>{let e=document.querySelector(s),r=e.getBoundingClientRect();return {r:r.toJSON(),under:getComputedStyle(e,'::before').content,plate:getComputedStyle(e,'::after').boxShadow,shadow:getComputedStyle(e).boxShadow};};let text=document.querySelector('#voiceTranscript'),panel=document.querySelector('#voiceReview');return {fab:read('#appVoiceFab'),cross:read('#voiceCancel'),yes:read('#voiceApprove'),panel:panel.getBoundingClientRect().toJSON(),screen:document.querySelector('.screen').getBoundingClientRect().toJSON(),scale:document.querySelector('.screen').getBoundingClientRect().width/document.querySelector('.screen').offsetWidth,text:text.getBoundingClientRect().toJSON(),textOpacity:getComputedStyle(text).opacity,textMouthHidden:document.querySelector('#voiceReviewTextMouth').hidden,textBackground:getComputedStyle(text).backgroundColor,textShadow:getComputedStyle(text).boxShadow,face:read('#voiceReviewFace'),mouth:read('#voiceReviewMouth'),mouthBase:getComputedStyle(document.querySelector('#voiceReviewMouth')).backgroundColor,eyeColors:['#voiceCancel','#voiceApprove'].map(s=>getComputedStyle(document.querySelector(s)).color),mouthInner:read('#voiceReviewMouth .voice-mouth-inner'),mouthInnerColor:getComputedStyle(document.querySelector('#voiceReviewMouth .voice-mouth-inner')).backgroundColor,frame:read('#voiceReviewFrame'),textPadding:parseFloat(getComputedStyle(text).paddingTop),line:parseFloat(getComputedStyle(text).lineHeight),mouthHidden:document.querySelector('#voiceReviewMouth').getAttribute('aria-hidden'),mouthPointer:getComputedStyle(document.querySelector('#voiceReviewMouth')).pointerEvents,side:text.dataset.side,down:panel.dataset.direction==='down'};});
 near(g.fab.r.width,g.cross.r.width);near(g.fab.r.width,g.yes.r.width);
 // The approval eye replaces the voice button at the same screen position.
 near(g.yes.r.left,g.fab.r.left,.8);near(g.yes.r.top,g.fab.r.top,.8);near(g.yes.r.right,g.fab.r.right,.8);near(g.yes.r.bottom,g.fab.r.bottom,.8);
 let margin=g.screen.width*2.5/70.66972, visualInset=Math.min(7*g.scale, g.cross.r.width*.18);
 let frameInset=Math.round(Math.min(3,g.cross.r.width/g.scale*.08))*g.scale;
 let frameLeft=Math.min(g.cross.r.left,g.yes.r.left)+frameInset,frameRight=Math.max(g.cross.r.right,g.yes.r.right)-frameInset;
 let frameTop=Math.min(g.cross.r.top,g.yes.r.top)+frameInset,frameBottom=Math.max(g.cross.r.bottom,g.yes.r.bottom)-frameInset;
 near(g.frame.r.left,frameLeft,.8);near(g.frame.r.right,frameRight,.8);near(g.frame.r.top,frameTop,.8);near(g.frame.r.bottom,frameBottom,.8);
 assert(g.text.width<=g.scale+.1 && g.text.height<=g.scale+.1 && g.textOpacity==='0' && g.textMouthHidden,'no text surface is reserved above the eye frame');
 near(g.text.top,g.frame.r.bottom,1.5);assert(g.text.top>=g.frame.r.top-1 && g.text.bottom<=g.frame.r.bottom+2);
 near(g.face.r.left,g.frame.r.left,.8);near(g.face.r.right,g.frame.r.right,.8);near(g.face.r.top,g.frame.r.top,.8);near(g.face.r.bottom,g.frame.r.bottom,.8);
 let topGap=Math.min(g.cross.r.top,g.yes.r.top)+visualInset-g.frame.r.top;
 let leftGap=Math.min(g.cross.r.left,g.yes.r.left)+visualInset-g.frame.r.left;
 let rightGap=g.frame.r.right-(Math.max(g.cross.r.right,g.yes.r.right)-visualInset);
 let bottomGap=g.frame.r.bottom-(Math.max(g.cross.r.bottom,g.yes.r.bottom)-visualInset);
 near(leftGap,topGap,.8);near(rightGap,topGap,.8);near(bottomGap,topGap,.8);
 // The red control's left screen margin always equals the green's right margin.
 near(g.cross.r.left-g.screen.left,g.screen.right-g.yes.r.right,.8);
 assert(!g.frame.shadow.includes('0.5px'),'no extra rim at the eye-frame boundary');
 near(g.text.top,g.frame.r.bottom,1.5);
 assert.notEqual(g.fab.under,'none');assert.equal(g.cross.under,'none');assert(!g.cross.plate.includes('inset'));assert(!g.yes.shadow.includes('inset'));
 assert.equal(g.mouthHidden,null);assert.equal(await p.$('#voiceMouthEditor'),null);assert.equal(g.mouthPointer,'none');assert.equal(g.mouthBase,theme==='dark'?'rgb(34, 38, 43)':'rgb(211, 215, 223)');assert(g.mouthInner.shadow.includes('inset'));assert.equal(g.mouthInnerColor,'rgb(0, 0, 0)');assert.deepEqual(g.eyeColors,theme==='dark'?['rgb(168, 94, 98)','rgb(100, 149, 109)']:['rgb(128, 60, 64)','rgb(53, 93, 64)']);
 near(g.mouth.r.left+g.mouth.r.width/2,(g.cross.r.left+g.cross.r.width/2+g.yes.r.left+g.yes.r.width/2)/2,.8);
 assert(g.mouth.r.width<=g.cross.r.width*.46+1 && g.mouth.r.height<=g.cross.r.width*.24+1,'mouth is compact inside the eye frame');
 near(g.frame.r.bottom-g.mouth.r.bottom,g.screen.width*2.5/70.66972,.8);
 let lipGap=Math.min(g.screen.width*2.5/70.66972,g.cross.r.width*.24/3,g.mouth.r.width/2,g.mouth.r.height/2);
 near(g.mouthInner.r.width,g.mouth.r.width-2*lipGap,.8);near(g.mouthInner.r.height,g.mouth.r.height-2*lipGap,.8);assert(g.mouth.r.bottom<=g.frame.r.bottom+1);
 if(Math.abs(g.cross.r.left-g.yes.r.left)<1)assert(Math.abs(g.cross.r.top-g.yes.r.top)>=g.cross.r.height-1,'centred controls separate vertically');
 else assert(Math.abs(g.cross.r.left-g.yes.r.left)>=g.cross.r.width-1,'mirrored controls do not overlap');
 assert(g.text.left>=g.frame.r.left-1 && g.text.right<=g.frame.r.right+1);
 assert.equal(g.textBackground,'rgba(0, 0, 0, 0)');assert.equal(g.textShadow,'none');
 assert.equal(await p.$('.voice-review-wave'),null);if(edge==='top')assert(g.down);if(edge==='bottom')assert(!g.down);
 await p.close();
}
// Default unmoved floating button: green still replaces the voice button.
{
 const p=await browser.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});await p.evaluate(()=>document.querySelector('#appVoiceFab').click());
 const g=await p.evaluate(()=>{let r=e=>document.querySelector(e).getBoundingClientRect(),s=r('.screen'),t=r('#voiceTranscript'),fr=r('#voiceReviewFrame'),n=r('#voiceCancel'),y=r('#voiceApprove'),f=r('#appVoiceFab'),cs=getComputedStyle(document.querySelector('#voiceTranscript'));return {red:n.left-s.left,green:s.right-y.right,text:{left:t.left,right:t.right,top:t.top,bottom:t.bottom,width:t.width,height:t.height,opacity:cs.opacity,textMouthHidden:document.querySelector('#voiceReviewTextMouth').hidden},fab:{left:f.left,top:f.top,right:f.right,bottom:f.bottom},yes:{left:y.left,top:y.top,right:y.right,bottom:y.bottom},frame:{left:fr.left,top:fr.top,right:fr.right,bottom:fr.bottom},screen:{left:s.left,top:s.top,right:s.right,bottom:s.bottom},no:{left:n.left,top:n.top,right:n.right,bottom:n.bottom},scale:s.width/document.querySelector('.screen').offsetWidth};});
 near(g.red,g.green,.8);assert(g.text.width<=g.scale+.1 && g.text.height<=g.scale+.1 && g.text.opacity==='0' && g.text.textMouthHidden);near(g.text.top,g.frame.bottom,1.5);assert(g.text.left>=g.frame.left-1 && g.text.right<=g.frame.right+1);
 near(g.yes.left,g.fab.left,.8);near(g.yes.top,g.fab.top,.8);near(g.yes.right,g.fab.right,.8);near(g.yes.bottom,g.fab.bottom,.8);
 let inset=Math.round(Math.min(3,(g.yes.right-g.yes.left)/g.scale*.08))*g.scale;
 near(g.frame.left,Math.min(g.no.left,g.yes.left)+inset,.8);near(g.frame.right,Math.max(g.no.right,g.yes.right)-inset,.8);
 near(g.frame.top,Math.min(g.no.top,g.yes.top)+inset,.8);near(g.frame.bottom,Math.max(g.no.bottom,g.yes.bottom)-inset,.8);
 await p.close();
}
console.log('Green matches the voice anchor, red mirrors its screen margin, eye/mouth geometry and no text area above the eye frame remain');}finally{await browser.close();}
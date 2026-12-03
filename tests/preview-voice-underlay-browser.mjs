import assert from 'node:assert/strict';import {pathToFileURL} from 'node:url';
const {default:puppeteer}=await import(pathToFileURL(process.env.PUPPETEER_MODULE).href);
const browser=await puppeteer.launch({executablePath:process.env.CHROME_BIN,args:['--no-sandbox','--disable-dev-shm-usage']});
const near=(a,b,t=.35)=>assert(Math.abs(a-b)<t,`${a} != ${b}`);
try {for(const theme of ['light','dark']) for(const size of ['small','medium','large']) for(const zoom of [.5,1]) for(const viewportWidth of [320,1100]) for(const edge of ['left','right','top','bottom']) {
 const p=await browser.newPage();await p.setViewport({width:viewportWidth,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});
 await p.evaluate(({theme,size,zoom})=>{document.querySelector('#superPage').dataset.theme=theme;document.querySelector('.stage .screen').dataset.buttonSize=size;document.documentElement.style.setProperty('--preview-zoom',zoom);},{theme,size,zoom});
 await p.focus('#appVoiceFab');await p.keyboard.down('Alt');await p.keyboard.press(({left:'ArrowLeft',right:'ArrowRight',top:'ArrowUp',bottom:'ArrowDown'})[edge]);await p.keyboard.up('Alt');
 const g=await p.evaluate(()=>{let fab=document.querySelector('#appVoiceFab');fab.click();const read=s=>{let e=document.querySelector(s),r=e.getBoundingClientRect();return {r:r.toJSON(),under:getComputedStyle(e,'::before').content,plate:getComputedStyle(e,'::after').boxShadow,shadow:getComputedStyle(e).boxShadow};};let text=document.querySelector('#voiceTranscript'),panel=document.querySelector('#voiceReview');return {fab:read('#appVoiceFab'),cross:read('#voiceCancel'),yes:read('#voiceApprove'),wave:read('.voice-review-wave'),panel:panel.getBoundingClientRect().toJSON(),screen:document.querySelector('.screen').getBoundingClientRect().toJSON(),text:text.getBoundingClientRect().toJSON(),side:text.dataset.side,down:panel.dataset.direction==='down'};});
 near(g.fab.r.width,g.cross.r.width);near(g.fab.r.width,g.yes.r.width);
 let margin=g.screen.width*5/70.66972;
 near(g.text.left-g.screen.left,margin,.8);near(g.screen.right-g.text.right,margin,.8);
 assert(g.screen.bottom-g.text.bottom>=margin-.8);if(edge==='bottom')near(g.screen.bottom-g.text.bottom,margin,.8);
 near(g.cross.r.left-g.text.left,margin,.8);near(g.text.right-g.yes.r.right,margin,.8);
 near(g.cross.r.top-g.text.top,margin,.8);
 near(g.wave.r.left-g.cross.r.right,g.yes.r.left-g.wave.r.right,.8);
 assert.notEqual(g.fab.under,'none');assert.notEqual(g.wave.under,'none');assert.equal(g.cross.under,'none');assert(!g.cross.plate.includes('inset'));assert(!g.yes.shadow.includes('inset'));
 assert(g.cross.r.left<g.yes.r.left);assert(g.text.left<=g.panel.left+.8 && g.text.right>=g.panel.right-.8);
 assert(g.text.top<=g.panel.top+.8 && g.text.bottom>=g.panel.bottom-.8);
 if(edge==='top')assert(g.down);if(edge==='bottom')assert(!g.down);
 await p.close();
}
// Default unmoved floating button: the panel is also aligned to the lower margin.
{
 const p=await browser.newPage();await p.setViewport({width:1100,height:1050});await p.emulateMediaFeatures([{name:'prefers-reduced-motion',value:'reduce'}]);
 await p.goto(process.env.PREVIEW_URL||'http://127.0.0.1:4173/',{waitUntil:'load'});await p.evaluate(()=>document.querySelector('#appVoiceFab').click());
 const g=await p.evaluate(()=>{let s=document.querySelector('.screen').getBoundingClientRect(),t=document.querySelector('#voiceTranscript').getBoundingClientRect();return {left:t.left-s.left,right:s.right-t.right,bottom:s.bottom-t.bottom,margin:s.width*5/70.66972}});
 near(g.left,g.margin,.8);near(g.right,g.margin,.8);near(g.bottom,g.margin,.8);await p.close();
}
console.log('5mm grid and control margins, toggle track and adaptive row across edges, sizes, zoom, widths and themes');}finally{await browser.close();}

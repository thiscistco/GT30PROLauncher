const assert=require('assert'),fs=require('fs'),vm=require('vm');
const html=fs.readFileSync('preview/index.html','utf8');
const js=fs.readFileSync('preview/voice-preview.js','utf8');
assert.match(html,/<button class="home-voice" id="homeVoice"[^>]*type="button"/);
assert.match(html,/\.home-voice \{[^}]*z-index:6;[^}]*bottom:calc\(1\.2% \+ 13\.75px \+ 3mm\);[^}]*left:calc\(50% - 40px\);[^}]*transform:translateX\(-50%\)/);
assert(!html.includes('home-screen-glass'));
assert(!html.includes('glass-parallax'));
assert.match(html,/\.home-voice\[hidden\] \{ display:none; \}/);
assert.match(html,/\.home-voice \{[^}]*color:#ffcd6a/);
assert.equal((html.match(/class="home-voice-bar"/g)||[]).length,5);
assert.match(html,/prefers-reduced-motion: reduce\) \{ \.home-voice\.voice-demo \.home-voice-bar \{ animation:none;/);
assert.match(html,/assets\/voice-command\.svg\?v=3/);
assert.match(html,/<script src="voice-preview\.js\?v=3"><\/script>/);
assert(!/SpeechRecognition|getUserMedia|webkitSpeechRecognition/.test(js));
let handlers={},observers=[];
let classes=new Set(), timers=[];
let button={hidden:false,classList:{add(v){classes.add(v);},remove(v){classes.delete(v);}},setAttribute(){},addEventListener(type,fn){handlers[type]=fn;}};
let status={textContent:''};
let ids=['drawerPage','superPage','clockPage','calendarPage','weatherPage','timetablePage','notesPage','pathDraw'];
let pages=Object.fromEntries(ids.map(id=>[id,{hidden:true}]));
let elements={homeVoice:button,voicePreviewStatus:status,...pages};
class Observer { constructor(fn){this.fn=fn;} observe(el,options){assert.deepEqual(Array.from(options.attributeFilter),['hidden']); observers.push([el,this.fn]);} }
vm.runInNewContext(js,{document:{getElementById(id){return elements[id];}},MutationObserver:Observer,setTimeout(fn,delay){assert.equal(delay,500);timers.push(fn);return 1;},clearTimeout(){}});
assert.equal(button.hidden,false); handlers.click(); assert.match(status.textContent,/Simulasi saja/); assert.match(status.textContent,/preview tidak mengakses mikrofon/);
assert(classes.has('voice-demo')); handlers.click(); assert(!classes.has('voice-demo'));
handlers.pointerdown({button:0,pointerId:1}); timers.pop()(); assert(classes.has('voice-demo')); handlers.pointerup({type:'pointerup'}); assert(!classes.has('voice-demo'));
for (const page of Object.values(pages)) {
  page.hidden=false; observers.find(([el])=>el===page)[1](); assert.equal(button.hidden,true);
  page.hidden=true; observers.find(([el])=>el===page)[1](); assert.equal(button.hidden,false);
}
console.log('Voice preview: simulated click, hold, page focus and no microphone OK');

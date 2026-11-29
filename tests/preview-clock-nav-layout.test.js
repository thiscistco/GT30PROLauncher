const assert=require('assert'),fs=require('fs'),nav=require('../preview/clock-nav-layout.js');
function close(a,b){assert(Math.abs(a-b)<1e-8,`${a} != ${b}`)}
let m=nav.margins({left:10,right:410,width:400},{left:81},{left:345},1,16);
close(m.left,71);close(m.right,81);close(410-m.right,345-16);
// Screen zoom/preview scaling preserves CSS-space alignment and separation.
m=nav.margins({left:20,right:820,width:800},{left:162},{left:690},2,16);
close(m.left,71);close(m.right,81);close(820-m.right*2,690-32);
assert.equal(nav.margins({width:0},{},{},1,16),null);assert.equal(nav.margins({width:100},{},{},Infinity,16),null);
m=nav.margins({left:0,right:100,width:100},{left:90},{left:20},1,16);assert.equal(m.left,90);assert.equal(m.right,10);
assert(m.left+m.right<=100);
const source=fs.readFileSync('preview/clock-nav-layout.js','utf8');assert.match(source,/ResizeObserver/);assert.match(source,/MutationObserver/);assert.match(source,/attributeFilter:\['hidden'\]/);assert.match(source,/if\(page.hidden\) return/);assert.match(source,/active\.getBoundingClientRect/);
// Exercise the observer lifecycle and actual style writes using deterministic layout.
let frame={left:10,right:410,width:400}, panelBox={left:81,width:258}, fabBox={left:345,width:56};
let callbacks={},observed=[],page={hidden:true,querySelector(){return stage}},stage={offsetWidth:400,getBoundingClientRect(){return frame}},panel={getBoundingClientRect(){return panelBox}},fab={getBoundingClientRect(){return fabBox}},bar={style:{},scrollLeft:0,querySelector(){return null}};
const doc={getElementById(id){return {clockPage:page,clockPanelScroll:panel,clockTabs:bar,appVoiceFab:fab}[id]}};
const win={document:doc,requestAnimationFrame(fn){fn()},addEventListener(event,fn){callbacks[event]=fn},ResizeObserver:class {constructor(cb){callbacks.resizeObserver=cb} observe(el){observed.push(el)}},MutationObserver:class {constructor(cb){callbacks.mutation=cb} observe(el,opts){assert.equal(el,page);assert.deepEqual(opts.attributeFilter,['hidden'])}}};
nav.mount(win);assert.equal(bar.style.marginLeft,undefined);assert.equal(observed.length,3);page.hidden=false;callbacks.mutation();close(parseFloat(bar.style.marginLeft),71);close(parseFloat(bar.style.marginRight),74.6);
frame={left:10,right:410,width:400}; panelBox={left:110,width:200};fabBox={left:325,width:56};callbacks.resizeObserver();close(parseFloat(bar.style.marginLeft),100);close(parseFloat(bar.style.marginRight),94.6);assert(callbacks.resize);
console.log('Clock nav geometry: aligned panel, FAB clearance, scaled preview, observers and narrow bounds OK');

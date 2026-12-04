// Run the actual chooser code with a minimal DOM to test unlimited selection and controls.
const fs=require('fs'),vm=require('vm'),assert=require('assert');
const html=fs.readFileSync('preview/index.html','utf8');
const code=html.match(/var cities = \[\['Jakarta'[\s\S]*?(?=    \[\['timerHourWheel')/)[0];
class Node {
 constructor(tag='div'){this.tag=tag;this.children=[];this.dataset={};this.attrs={};this.listeners={};this.hidden=false;this.checked=false;this.textContent='';}
 appendChild(v){this.children.push(v);return v}
 setAttribute(k,v){this.attrs[k]=v}
 addEventListener(k,v){this.listeners[k]=v}
 focus(){Node.focused=this}
 querySelectorAll(selector){let all=[];function walk(n){n.children.forEach(c=>{all.push(c);walk(c)})}walk(this);if(selector==='input')return all.filter(n=>n.tag==='input');if(selector==='input:checked')return all.filter(n=>n.tag==='input'&&n.checked);if(selector==='.clock-city-time')return all.filter(n=>n.className==='clock-city-time');return []}
}
const box=new Node(),list=new Node(),world=new Node(),button=new Node('button'),close=new Node('button');box.hidden=true;box.appendChild(list);
const els={previewCities:box,previewCityList:list,previewWorld:world,previewCitiesButton:button,previewCitiesClose:close};
const context={document:{createElement:t=>new Node(t)},byId:id=>els[id],Intl,Date,setInterval:()=>{},activeClockTab:'world',selectClockTab(){}};
vm.runInNewContext(code,context);
let inputs=box.querySelectorAll('input'), selected=()=>inputs.filter(x=>x.checked);
assert.equal(selected().length,4);assert.deepEqual(selected().map(x=>x.attrs['aria-label']),['Jakarta','Singapore','Tokyo','London']);
button.listeners.click.call(button);assert(!box.hidden);assert.strictEqual(Node.focused,close);assert.equal(button.attrs['aria-expanded'],'true');
assert(box.querySelectorAll('.clock-city-time').every(t=>/^\d{2}:\d{2}$/.test(t.textContent)));
let seoul=inputs.find(i=>i.attrs['aria-label']==='Seoul');seoul.checked=true;seoul.listeners.change();assert(seoul.checked);assert.equal(selected().length,5);
for(const input of inputs) {input.checked=true;input.listeners.change();} assert.equal(selected().length,12);
for(const input of inputs) {input.checked=false;input.listeners.change();} assert.equal(selected().length,0);
assert(!html.includes('Maksimal 4 kota') && !html.includes('previewCityLimit'));
close.listeners.click();assert(box.hidden);assert.strictEqual(Node.focused,button);assert.equal(button.attrs['aria-expanded'],'false');
assert(html.includes('.city-chooser-scroll::-webkit-scrollbar-track'));assert(html.includes('.city-chooser-scroll::-webkit-scrollbar-thumb'));assert(html.includes('scrollbar-color:var(--city-scroll-thumb) var(--city-scroll-track)'));
console.log('City chooser: unlimited selection, live times, focus and soft scrollbar OK');

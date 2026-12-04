// Alphabetical row-major sorting, old saved orders ignored, and dynamic additions.
const vm=require('vm'),fs=require('fs'),assert=require('assert');
let observer;
const items=['Zebra','Jam','Catatan','Cuaca','Kalender','Aplikasi','Notes','Editor Kebun'].map((label,i)=>({id:'i'+i,getAttribute(){return label},style:{setProperty(k,v){this[k]=v}}}));
const grid={children:items,appendChild(el){let i=items.indexOf(el);if(i>=0)items.splice(i,1);items.push(el)}};
vm.runInNewContext(fs.readFileSync('preview/super-reorder.js','utf8'),{window:{},localStorage:{getItem(){return null}},document:{getElementById(id){return id==='superGrid'?grid:null}},MutationObserver:class {constructor(fn){observer=fn}observe(){} }});
assert.deepEqual(items.map(x=>x.getAttribute()),['Aplikasi','Catatan','Cuaca','Editor Kebun','Jam','Kalender','Notes','Zebra']);
assert.equal(items[6].style['--column'],0);assert.equal(items[6].style['--row-count'],2);
items.push({id:'new',getAttribute(){return 'Buku'},style:{setProperty(k,v){this[k]=v}}});observer();assert.equal(items[1].getAttribute(),'Buku');
console.log('Super App alphabetical row-major order and dynamic updates OK');

// Free-cell arrangement: alphabetical placement into the lowest cells, persisted custom moves.
const vm=require('vm'),fs=require('fs'),assert=require('assert');
let observer, superPageCallback;
const localStorageData=new Map();
const makeItem=(id,label)=>({id,classList:{contains:()=>false},getAttribute(name){return name==='aria-label'?label:null},style:{left:'0px',top:'0px',setProperty(k,v){this[k]=v}}});
const items=[makeItem('a','Zebra'),makeItem('b','Jam'),makeItem('c','Catatan'),makeItem('d','Cuaca'),makeItem('e','Kalender'),makeItem('f','Aplikasi'),makeItem('g','Notes'),makeItem('h','Editor Kebun')];
const grid={children:items,clientWidth:600,clientHeight:900,parentElement:{clientWidth:600},style:{setProperty(){}},addEventListener(){},appendChild(el){items.push(el)},getBoundingClientRect(){return {left:0,top:0}}};
const storage={getItem(k){return localStorageData.has(k)?localStorageData.get(k):null},setItem(k,v){localStorageData.set(k,String(v))},removeItem(k){localStorageData.delete(k)}};
const context={window:{},localStorage:storage,document:{getElementById(id){if(id==='superGrid')return grid;if(id==='superPage')return superPageStub;const found=items.find(i=>i.id===id);return found||null},createElement(){return makeItem('indicator','')}},MutationObserver:class {constructor(fn){observer=fn}observe(){} },addEventListener(){},getComputedStyle(){return {getPropertyValue(){return '60'}}}};
const superPageStub={hidden:false};
vm.runInNewContext(fs.readFileSync('preview/super-reorder.js','utf8'),context);
const cells=JSON.parse(localStorageData.get('gt30_super_cells_v1'));
const order=cells.filter(Boolean);
assert.deepEqual(order,['f','c','d','h','b','e','g','a'],'alphabetical fill of lowest cells');
assert.equal(cells[0],'f');
console.log('Super App free-cell alphabetical placement OK');

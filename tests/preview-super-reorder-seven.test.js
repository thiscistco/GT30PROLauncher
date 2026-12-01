// Exercise keyboard reordering across a six-column row, including persistence.
const vm=require('vm'), fs=require('fs'), assert=require('assert');
const callbacks={},documentCallbacks={}, saved={};
const items=Array.from({length:12},(_,i)=>({id:'item'+i,style:{setProperty(){}},focus(){this.focused=true},closest(){return this}}));
const grid={children:items,addEventListener(type,fn){callbacks[type]=fn},appendChild(el){let i=items.indexOf(el); if(i>=0)items.splice(i,1);items.push(el)},insertBefore(el,before){let i=items.indexOf(el);if(i>=0)items.splice(i,1);let j=before?items.indexOf(before):-1;if(j<0)items.push(el);else items.splice(j,0,el)}};
Object.defineProperty(Object.prototype,'nextSibling',{configurable:true,get(){let i=items.indexOf(this);return i>=0?items[i+1]||null:null}});
const document={getElementById(){return grid},addEventListener(type,fn){documentCallbacks[type]=fn}};
const localStorage={getItem(){return null},setItem(key,value){saved[key]=value}};
vm.runInNewContext(fs.readFileSync('preview/super-reorder.js','utf8'),{document,localStorage,window:{},setTimeout,clearTimeout,Event:class {},MutationObserver:class {observe(){}}});
const moved=items[0];let prevented=false;
callbacks.keydown({altKey:true,key:'ArrowDown',target:moved,preventDefault(){prevented=true}});
assert(prevented);assert.strictEqual(items.indexOf(moved),6);assert(moved.focused);assert.equal(JSON.parse(saved.gt30_super_order_v1)[6],'item0');
callbacks.keydown({altKey:true,key:'ArrowUp',target:moved,preventDefault(){}});assert.strictEqual(items.indexOf(moved),0);
callbacks.keydown({altKey:true,key:'ArrowRight',target:moved,preventDefault(){}});assert.strictEqual(items.indexOf(moved),1);
callbacks.keydown({altKey:false,key:'ArrowDown',target:moved,preventDefault(){throw new Error('unexpected')}});assert.strictEqual(items.indexOf(moved),1);
delete Object.prototype.nextSibling;
console.log('Super App keyboard reorder: six-column vertical moves, horizontal moves, focus and persistence OK');

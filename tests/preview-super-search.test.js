// Run with: node tests/preview-super-search.test.js
const assert=require('assert'), fs=require('fs'), vm=require('vm');
class Element {
  constructor(id='',label='') { this.id=id;this.attrs={'aria-label':label};this.children=[];this.listeners={};this.hidden=false;this.value='';this.textContent='';this.clicks=0; }
  addEventListener(type,fn) { (this.listeners[type]??=[]).push(fn); }
  dispatch(type) { for(const fn of this.listeners[type]||[]) fn(); }
  click() { this.clicks++;this.dispatch('click'); }
  getAttribute(k) { return this.attrs[k]; }
  setAttribute(k,v) { this.attrs[k]=v; }
  appendChild(el) { this.children.push(el); }
  replaceChildren() { this.children=[]; }
}
const input=new Element('superSearch'), results=new Element('superSuggestions'), grid=new Element('superGrid');
const jam=new Element('openClockModule','Jam'), weather=new Element('superWeather','Cuaca belum tersedia'), app=new Element('app','Kalkulator');
grid.children=[jam,weather,app]; const settings=new Element('openSettingsModule','Setelan'), back=new Element('superBack'), favorite=new Element('drawerFavorite'); favorite.attrs['aria-pressed']='false';
const ids=Object.fromEntries([input,results,grid,settings,back,favorite].map(x=>[x.id,x]));
vm.runInNewContext(fs.readFileSync('preview/super-search.js','utf8'),{document:{getElementById:id=>ids[id],createElement:()=>new Element()}});
function search(value) {input.value=value;input.dispatch('input');}
search('kAlK'); assert.equal(results.children[0].textContent,'Kalkulator'); results.children[0].click(); assert.equal(app.clicks,1);assert(results.hidden);assert.equal(input.value,'');
search('cuaca');assert.equal(results.children[0].textContent,'Cuaca');results.children[0].click();assert.equal(weather.clicks,1);
search('set');assert.equal(results.children[0].textContent,'Setelan');results.children[0].click();assert.equal(settings.clicks,1);
search('tidak ada');assert.equal(results.children[0].textContent,'Tidak ada hasil di Super App');back.click();assert(results.hidden);
favorite.click();assert.equal(favorite.attrs['aria-pressed'],'true');favorite.click();assert.equal(favorite.attrs['aria-pressed'],'false');
console.log('Super App search: case-insensitive built-in and shortcut suggestions, navigation and empty state OK');

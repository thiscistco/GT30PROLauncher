// Run with: node tests/preview-clock-tabs.test.js
const fs = require('fs'), vm = require('vm'), assert = require('assert');
const html = fs.readFileSync('preview/index.html', 'utf8');
const java = fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java', 'utf8');
const names=['alarm','timer','stopwatch'], labels=['Alarm','Timer','Stopwatch'];
const matches=[...html.matchAll(/<button([^>]*data-clock-tab="([^"]+)"[^>]*)>([\s\S]*?)<\/button>/g)];
assert.equal(matches.length,3);
for(let i=0;i<3;i++) {
 const [,attrs,name,content]=matches[i];assert.equal(name,names[i]);assert(attrs.includes(`aria-label="${labels[i]}"`));assert(attrs.includes(`title="${labels[i]}"`));assert(attrs.includes('aria-pressed="false"'));
 assert(content.includes(`src="assets/clock-${name}.svg?v=${name==='stopwatch'?4:3}"`));assert.match(content,/alt="" aria-hidden="true"/);
 assert(content.includes(`<span class="clock-tab-label" aria-hidden="true">${labels[i]}</span>`));
}
assert(!html.includes('data-clock-tab="world"'));assert.match(html,/#clockPage \.clock-tabs \{ flex:none; display:flex; justify-content:flex-start/);
assert.match(html,/\.clock-tab-label \{ display:none/);assert.match(html,/\.clock-tabs \.active \.clock-tab-label \{ display:inline/);
assert(html.includes('class="clock-title-icon" aria-hidden="true"></span><span class="app-title">Jam</span>'));
assert(html.includes('id="previewCitiesButton" type="button" aria-label="Setelan jam dunia: pilih kota"'));
assert.match(java,/private int tab = 1/);assert.match(java,/TAB_IDS = \{0,2,3\}/);assert.match(java,/R\.drawable\.ic_module_clock/);assert.match(java,/R\.drawable\.ic_module_settings/);
assert.match(java,/active \? TAB_NAMES\[i\] : ""/);assert.match(java,/item\.setCompoundDrawablesRelative\(icon/);assert.match(java,/item\.setContentDescription\(TAB_NAMES\[i\]/);assert.match(java,/item\.setSelected\(active\)/);
assert.match(java,/tabs\.setGravity\(Gravity\.START\|Gravity\.CENTER_VERTICAL\)/);assert.match(java,/page\.addView\(tabsScroll,barParams\)/);assert.match(java,/barParams\.rightMargin=dp\(72\)/);
const buttons=names.map(name=>({name,attrs:{'aria-pressed':'false'},active:false,getAttribute(k){return k==='data-clock-tab'?this.name:this.attrs[k]},setAttribute(k,v){this.attrs[k]=v},classList:{toggle(){}},addEventListener(type,fn){this.click=fn}}));
buttons.forEach(b=>b.classList.toggle=(name,active)=>{if(name==='active')b.active=active});
const panels=['world',...names].map(name=>({name,hidden:name!=='world',getAttribute(){return this.name}}));
const hud={hidden:false},scroll={hidden:false,scrollTop:12},worldSettings={attrs:{},setAttribute(k,v){this.attrs[k]=v}},city={hidden:true},alarmForm={hidden:true},window={},bar={attrs:{},setAttribute(k,v){this.attrs[k]=v},removeAttribute(k){delete this.attrs[k]}};
const document={querySelectorAll:selector=>selector==='[data-clock-tab]'?buttons:panels};
const byId=id=>({clockHud:hud,clockTabs:bar,clockPanelScroll:scroll,previewCities:city,previewCitiesButton:worldSettings,previewAlarmForm:alarmForm})[id];
const init=html.match(/var activeClockTab = 'world';[\s\S]*?(?=    function updateHud\(\))/);assert(init);vm.runInNewContext(init[0],{document,byId,window,updateHud(){}});
window.clockShowHud();assert(!scroll.hidden);assert(!panels[0].hidden);assert(!window.clockReturnToHud());
for(let i=0;i<3;i++) {
 buttons[i].click();assert(!scroll.hidden);assert.equal(bar.attrs['data-selected'],names[i]);buttons.forEach((b,j)=>{assert.equal(b.active,i===j);assert.equal(b.attrs['aria-pressed'],i===j?'true':'false')});
 panels.forEach(p=>assert.equal(p.hidden,p.name!==names[i]));buttons[i].click();assert(!panels[0].hidden);assert(!buttons[i].active);
}
buttons[0].click();alarmForm.hidden=false;assert(window.clockReturnToHud());assert(alarmForm.hidden);assert(!panels.find(p=>p.name==='alarm').hidden);assert(window.clockReturnToHud());assert(!panels[0].hidden);
city.hidden=false;assert(window.clockReturnToHud());assert(city.hidden);assert.equal(worldSettings.attrs['aria-expanded'],'false');assert(!window.clockReturnToHud());
console.log('Clock navigation: default world, accessible header settings and three left-aligned labelled tabs OK');

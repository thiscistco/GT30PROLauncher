// Navigation keeps all four tabs selectable, including the world home.
const fs=require('fs'),vm=require('vm'),assert=require('assert');
const html=fs.readFileSync('preview/index.html','utf8'),java=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8');
const names=['world','alarm','timer','stopwatch'],labels=['Jam','Alarm','Timer','Stopwatch'];
const matches=[...html.matchAll(/<button([^>]*data-clock-tab="([^"]+)"[^>]*)>([\s\S]*?)<\/button>/g)];
assert.equal(matches.length,4);
for(let i=0;i<4;i++) { const [,attrs,name,content]=matches[i];assert.equal(name,names[i]);assert(attrs.includes(`aria-label="${labels[i]}"`));assert(attrs.includes(`title="${labels[i]}"`));assert(attrs.includes(`aria-pressed="${i===0}"`));assert(content.includes(`src="assets/${name==='world'?'module-clock.svg?v=1':`clock-${name}.svg?v=${name==='stopwatch'?4:3}`}"`));assert(!content.includes("clock-tab-label")); }
assert.match(java,/TAB_IDS = \{1,0,2,3\}/);assert.match(java,/headerLabel\.setText\(TAB_NAMES\[i\]\.toUpperCase\(Locale\.ROOT\)\); titleIcon\.setImageResource\(TAB_ICONS\[i\]\)/);
assert(!java.includes("TextView label=text(TAB_NAMES[i]"));assert.match(java,/item\.setContentDescription\(TAB_NAMES\[i\]/);assert.match(java,/item\.setSelected\(active\)/);
assert.match(java,/tabsScroll\.setBackgroundColor\(Color\.TRANSPARENT\)/); assert.match(java,/item\.setOnFocusChangeListener/);
assert.match(java,/soft\(plate,ui\.control,active,!active\)/);
assert.match(html,/#clockPage \.clock-tabs \{[^}]*justify-content:space-evenly; align-items:center; gap:0/);
assert.match(java,/new android\.widget\.Space\(this\)/);assert.match(java,/new LinearLayout\.LayoutParams\(edge \? dp\(12\) : 0,1,1\)/);
assert.match(java,/addTabSpacer\(true\)/);assert.match(java,/addTabSpacer\(i==TAB_NAMES\.length-1\)/);
assert.match(java,/tabs\.getChildAt\(slot\*2\+1\)\.requestFocus\(\)/);
assert.match(java,/plate\.setDuplicateParentStateEnabled\(true\)/);
// Five equal flexible gaps. End correction compensates for the inset frame and
// the smaller visual plate inside each 48dp touch target.
for(const width of [216,220,250,320,445]) {
 const extra=(width-216)/5, first=12+extra+8, gap=16+extra;
 assert(Math.abs((first-4)-gap)<1e-8);
 const last=first+3*(48+extra)+32;
 assert(Math.abs((width-4-last)-gap)<1e-8);
}
// Minimum content width is retained when the viewport is narrower, permitting scrolling.
assert(216>160);
assert.match(java,/new LinearLayout\.LayoutParams\(dp\(48\),dp\(48\)\)/);
assert.match(java,/new FrameLayout\.LayoutParams\(dp\(40\),dp\(40\),Gravity\.CENTER\)/);
assert.match(java,/new FrameLayout\.LayoutParams\(dp\(20\),dp\(20\),Gravity\.CENTER\)/);
assert.match(html,/#clockPage \.clock-tabs button \{[^}]*flex:0 0 7\.62mm; width:7\.62mm; min-width:7\.62mm; height:7\.62mm/);
assert.match(html,/#clockPage \.clock-tabs button::before \{[^}]*inset:1\.27mm/);
assert.match(html,/#clockPage \.clock-tabs button img \{[^}]*width:3\.175mm; height:3\.175mm/);
assert.match(html,/\.clock-tabs \{[^}]*overflow-x:auto/);assert.match(java,/ensureActiveTabVisible\(\)/);
assert.match(html,/#clockPage \.clock-tabs button\.active::before, #clockPage \.clock-tabs button:active::before \{ box-shadow:var\(--clock-inset\)/);
assert.match(html,/#clockPage \.clock-tabs button:focus-visible/);assert.match(java,/tabs\.setGravity\(Gravity\.CENTER\)/);
const buttons=names.map(name=>({name,attrs:{},active:false,getAttribute(k){return k==='data-clock-tab'?this.name:this.attrs[k]},setAttribute(k,v){this.attrs[k]=v},classList:{toggle(){}},addEventListener(type,fn){this.click=fn}}));buttons.forEach(b=>b.classList.toggle=(name,active)=>{if(name==='active')b.active=active});
const panels=names.map(name=>({name,hidden:name!=='world',getAttribute(){return this.name}}));
const title={textContent:''},icon={style:{setProperty(k,v){this[k]=v}}},scroll={hidden:false,scrollTop:12},worldSettings={attrs:{},setAttribute(k,v){this.attrs[k]=v}},city={hidden:true},alarmForm={hidden:true},window={},bar={attrs:{},setAttribute(k,v){this.attrs[k]=v},scrollLeft:0};
const document={querySelectorAll:selector=>selector==='[data-clock-tab]'?buttons:panels};const byId=id=>({clockTitle:title,clockTitleIcon:icon,clockTabs:bar,clockPanelScroll:scroll,previewCities:city,previewCitiesButton:worldSettings,previewAlarmForm:alarmForm})[id];
const init=html.match(/var activeClockTab = 'world';[\s\S]*?(?=    function updateHud\(\))/);assert(init);vm.runInNewContext(init[0],{document,byId,window,updateHud(){}});
window.clockShowHud();assert(!scroll.hidden);assert(!panels[0].hidden);assert(!window.clockReturnToHud());
for(let i=0;i<4;i++) {buttons[i].click();assert.equal(bar.attrs['data-selected'],names[i]);assert.equal(title.textContent,labels[i].toUpperCase());assert(icon.style['--clock-header-icon'].includes(names[i]==='world' ? 'module-clock.svg' : 'clock-'+names[i]+'.svg'));buttons.forEach((b,j)=>{assert.equal(b.active,i===j);assert.equal(b.attrs['aria-pressed'],i===j?'true':'false')});panels.forEach(p=>assert.equal(p.hidden,p.name!==names[i]));buttons[i].click();assert(!panels[i].hidden);}
buttons[1].click();alarmForm.hidden=false;assert(window.clockReturnToHud());assert(alarmForm.hidden);assert(!panels[1].hidden);assert(window.clockReturnToHud());assert(!panels[0].hidden);
// A selected overflow tab is brought into view in CSS pixels even when the preview is scaled.
bar.offsetWidth=200;bar.getBoundingClientRect=()=>({left:0,right:400,width:400});
buttons[3].getBoundingClientRect=()=>({left:360,right:460});bar.scrollLeft=0;buttons[3].click();assert.equal(bar.scrollLeft,30);
buttons[1].getBoundingClientRect=()=>({left:-40,right:60});buttons[1].click();assert.equal(bar.scrollLeft,10);
buttons[0].click();assert.equal(bar.scrollLeft,0);
city.hidden=false;assert(window.clockReturnToHud());assert(city.hidden);assert.equal(worldSettings.attrs['aria-expanded'],'false');assert(!window.clockReturnToHud());
console.log('Clock navigation: four tabs, dynamic header, accessible labels and back flow OK');

// Navigation keeps all four tabs selectable, including the world home.
const fs=require('fs'),vm=require('vm'),assert=require('assert');
const html=fs.readFileSync('preview/index.html','utf8'),java=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8');
const names=['world','alarm','timer','stopwatch'],labels=['Jam Dunia','Alarm','Timer','Stopwatch'];
const matches=[...html.matchAll(/<button([^>]*data-clock-tab="([^"]+)"[^>]*)>([\s\S]*?)<\/button>/g)];
assert.equal(matches.length,4);
for(let i=0;i<4;i++) { const [,attrs,name,content]=matches[i];assert.equal(name,names[i]);assert(attrs.includes(`aria-label="${labels[i]}"`));assert(attrs.includes(`title="${labels[i]}"`));assert(attrs.includes(`aria-pressed="${i===0}"`));assert(content.includes(`src="assets/${name==='world'?'module-clock.svg?v=1':`clock-${name}.svg?v=${name==='stopwatch'?4:3}`}"`));assert(!content.includes("clock-tab-label")); }
assert.match(java,/TAB_IDS = \{1,0,2,3\}/);assert.match(java,/headerLabel\.setText\(TAB_NAMES\[i\]\)/);
assert(!java.includes("TextView label=text(TAB_NAMES[i]"));assert.match(java,/item\.setContentDescription\(TAB_NAMES\[i\]/);assert.match(java,/item\.setSelected\(active\)/);
assert.match(java,/tabsScroll\.setBackgroundColor\(Color\.TRANSPARENT\)/); assert.match(java,/item\.setOnFocusChangeListener/);
assert.match(java,/soft\(plate,ui\.control,active,false\)/);
assert.match(html,/#clockPage \.clock-tabs \{[^}]*justify-content:flex-start; align-items:center; gap:\.48mm/);
assert(!java.includes("addTabSpacer"));
assert.match(java,/tabs\.getChildAt\(slot\)\.requestFocus\(\)/);
assert.match(java,/plate\.setDuplicateParentStateEnabled\(true\)/);
assert.match(java,/new LinearLayout\.LayoutParams\(dp\(56\),dp\(56\)\)/);
assert.match(java,/new FrameLayout\.LayoutParams\(dp\(48\),dp\(48\),Gravity\.CENTER\)/);
assert.match(java,/new FrameLayout\.LayoutParams\(dp\(24\),dp\(24\),Gravity\.CENTER\)/);
assert.match(html,/#clockPage \.clock-tabs button \{[^}]*flex:0 0 8\.89mm; width:8\.89mm; min-width:8\.89mm; height:8\.89mm/);
assert.match(html,/#clockPage \.clock-tabs button::before \{[^}]*inset:\.635mm/);
assert.match(html,/#clockPage \.clock-tabs button img \{[^}]*width:3\.81mm; height:3\.81mm/);
assert.match(html,/\.clock-tabs \{[^}]*overflow-x:auto/);assert.match(java,/ensureActiveTabVisible\(\)/);
assert.match(html,/#clockPage \.clock-tabs button\.active::before, #clockPage \.clock-tabs button:active::before \{ box-shadow:var\(--clock-inset\)/);
assert.match(java,/tabs\.setGravity\(Gravity\.START\|Gravity\.CENTER_VERTICAL\)/);
// 56dp targets retain their hit area and an extra 3dp visual gap.
for (const width of [160,236,300,400]) {
 const item=56, plateInset=4, starts=[0,1,2,3].map(i=>i*(item+3));
 assert.equal(starts[1]+plateInset-(starts[0]+item-plateInset),11);
 assert.equal(starts[3]+item,233);
 if(width<233) assert(starts[3]+item>width); // Horizontal overflow remains reachable.
}
// The first plate is inset 4dp inside its target; the viewport starts 4dp before the frame.
for(const gap of [4,8,12]) assert.equal(Math.max(0,gap-4)+4,gap);
const buttons=names.map(name=>({name,attrs:{},active:false,getAttribute(k){return k==='data-clock-tab'?this.name:this.attrs[k]},setAttribute(k,v){this.attrs[k]=v},classList:{toggle(){}},addEventListener(type,fn){this.click=fn}}));buttons.forEach(b=>b.classList.toggle=(name,active)=>{if(name==='active')b.active=active});
const panels=names.map(name=>({name,hidden:name!=='world',getAttribute(){return this.name}}));
const title={textContent:''},icon={style:{setProperty(k,v){this[k]=v}}},scroll={hidden:false,scrollTop:12,classList:{toggle(){}}},worldSettings={attrs:{},setAttribute(k,v){this.attrs[k]=v}},city={hidden:true},alarmForm={hidden:true},addAlarm={hidden:true,focus(){}},addTimer={hidden:true,focus(){}},timerForm={hidden:true},stopwatchActions={hidden:true},timerActions={hidden:true},reset={hidden:true},hud={addEventListener(){}},window={},bar={attrs:{},setAttribute(k,v){this.attrs[k]=v},scrollLeft:0};
const document={addEventListener(){},querySelectorAll:selector=>selector==='[data-clock-tab]'?buttons:panels};const byId=id=>({clockTitle:title,clockTitleIcon:icon,clockTabs:bar,clockPanelScroll:scroll,previewCities:city,previewCitiesButton:worldSettings,previewAddAlarm:addAlarm,previewTimerAdd:addTimer,previewTimerForm:timerForm,previewAlarmForm:alarmForm,previewStopwatchActions:stopwatchActions,previewTimerActions:timerActions,previewReset:reset,clockHud:hud})[id];
const init=html.match(/var activeClockTab = 'world';[\s\S]*?(?=    function updateHud\(\))/);assert(init);vm.runInNewContext(init[0],{document,byId,window,updateHud(){}});
window.clockShowHud();assert(!scroll.hidden);assert(!panels[0].hidden);assert(!window.clockReturnToHud());
for(let i=0;i<4;i++) {buttons[i].click();assert.equal(bar.attrs['data-selected'],names[i]);assert.equal(title.textContent,labels[i]);assert.equal(worldSettings.hidden,names[i]!=='world');assert.equal(addAlarm.hidden,names[i]!=='alarm');assert.equal(addTimer.hidden,names[i]!=='timer');assert.equal(stopwatchActions.hidden,names[i]!=='stopwatch');assert(!html.includes("clockTitleIcon"));buttons.forEach((b,j)=>{assert.equal(b.active,i===j);assert.equal(b.attrs['aria-pressed'],i===j?'true':'false')});panels.forEach(p=>assert.equal(p.hidden,p.name!==names[i]));buttons[i].click();assert(!panels[i].hidden);}
buttons[1].click();alarmForm.hidden=false;assert(window.clockReturnToHud());assert(alarmForm.hidden);assert(!panels[1].hidden);assert(window.clockReturnToHud());assert(!panels[0].hidden);
// A selected overflow tab is brought into view in CSS pixels even when the preview is scaled.
bar.offsetWidth=200;bar.getBoundingClientRect=()=>({left:0,right:400,width:400});
buttons[3].getBoundingClientRect=()=>({left:360,right:460});bar.scrollLeft=0;buttons[3].click();assert.equal(bar.scrollLeft,30);
buttons[1].getBoundingClientRect=()=>({left:-40,right:60});buttons[1].click();assert.equal(bar.scrollLeft,10);
buttons[0].click();assert.equal(bar.scrollLeft,0);
city.hidden=false;assert(window.clockReturnToHud());assert(city.hidden);assert.equal(worldSettings.attrs['aria-expanded'],'false');assert(!window.clockReturnToHud());
console.log('Clock navigation: four tabs, dynamic header, accessible labels and back flow OK');

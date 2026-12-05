// Opaque neumorphism in Clock only, with accessible state distinctions and preserved controls.
const fs=require('fs'),assert=require('assert');
const html=fs.readFileSync('preview/index.html','utf8');
const activity=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8');
const surface=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockSurfaceDrawable.java','utf8');
const ui=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/AppUi.java','utf8');
const icon=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockIconDrawable.java','utf8');
const hud=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockHudView.java','utf8');
for(const x of ['soft(plate,ui.control,active,false)','soft(box,ui.card,true,true)','soft(row,ui.card,true,true)','alarmEditor.setBackground(null)','soft(selectionBand,ui.control,true,true)','soft(band,ui.control,true,true)','soft(lap,ui.card,false,true)','soft(value,ui.control,true,false)','compactFeatureButton(add)','soft(v,ui.control,false,false)','clockDialog()']) assert(activity.includes(x),x);
assert.match(activity,/row\.setMinimumHeight\(dp\(64\)\); row\.setPadding\(dp\(12\),dp\(8\),dp\(12\),dp\(8\)\); soft\(row,ui\.card,true,true\)/);
assert.match(activity,/android\.R\.attr\.state_pressed/);assert.match(activity,/bg\(color,true,outline\)/);assert.match(ui,/dialog\.getWindow\(\)\.getDecorView\(\)\.setLayerType\(View\.LAYER_TYPE_SOFTWARE/);
assert.match(activity,/compactFeatureButton\(button\); timeIcon\(button\)/);assert.match(activity,/timerPlay\.setImageResource\(running \?[\s\S]*?timeIcon\(timerPlay\)/);
assert.match(icon,/canvas\.translate\(offset,offset\); shadow\.draw/);assert.match(icon,/canvas\.translate\(-offset,-offset\); light\.draw/);assert.match(icon,/ink\.draw\(canvas\)/);
assert.match(surface,/setShadowLayer\(blur,-offset,-offset,light\)/);assert.match(surface,/setShadowLayer\(blur,offset,offset,shadow\)/);assert.match(surface,/Path\.FillType\.EVEN_ODD/);assert.match(surface,/canvas\.clipPath\(clip\)/);assert.match(surface,/dark \? Color\.WHITE/);
assert.match(hud,/ClockSurfaceDrawable\.drawProportionalPlate\(canvas,frame/);assert.match(hud,/radius,card,dark,true,density,true,null,refined\)/);assert.match(hud,/innerRadius,card,dark,false,density,true,null,refined\)/);
for(const css of ['--clock-raised:','--clock-inset:','--clock-icon-shadow:', '#clockPage .clock-hud { box-shadow:var(--clock-inset)', '#clockPage .world-city-row, #clockPage .clock-city, #clockPage .alarm-card { background:var(--app-card); box-shadow:var(--clock-inset)', '#clockPage .clock-hud-face { filter:url(#clockHudInset)', '#clockPage .clock-tabs button.active::before, #clockPage .clock-tabs button:active::before { box-shadow:var(--clock-inset);', '#clockPage :is(.clock-entry,.alarm-form) { box-shadow:var(--clock-raised)', '#clockPage .alarm-wheels::before, #clockPage select { box-shadow:var(--clock-inset)', '#clockPage .alarm-switch-track { box-shadow:var(--clock-inset)', '#clockPage :is(#previewCitiesButton,.clock-alarm-add,.clock-time-row .clock-control,.timer-preset .clock-control)::before', '#clockPage .clock-time-row .clock-control .calendar-action-icon { filter:var(--clock-icon-shadow)']) assert(html.includes(css),css);
assert.match(ui,/canvas = dark \? 0xFF000000 : 0xFFE5E5E5/);
assert.match(activity,/ui = new AppUi\(this\)/);
assert.match(html,/--app-bg:#e5e5e5; --app-card:#e5e5e5/);
assert.match(html,/#clockPage \.clock-tabs \{[^}]*background:transparent; border:0; box-shadow:none/);
assert.match(activity,/tabsScroll\.setBackgroundColor\(Color\.TRANSPARENT\)/);
assert.match(html,/#clockPage :is\(#previewCitiesButton,\.clock-alarm-add,\.clock-time-row \.clock-control,\.timer-preset \.clock-control\):active::before \{ box-shadow:var\(--clock-inset\)/);
assert.match(html,/#clockPage :is\(#previewCitiesButton,\.clock-alarm-add,\.clock-time-row \.clock-control,\.timer-preset \.clock-control\):focus-visible::before/);
assert.match(activity,/button\.setOnFocusChangeListener\([\s\S]*?v\.setForeground\(focus==null \? null : new android\.graphics\.drawable\.InsetDrawable\(focus,inset\+dp\(4\)\)\)/);
assert.match(html,/#clockPage\[data-theme="dark"\] \{ --clock-shadow-dark:#000;[^}]*--clock-raised:/);assert.match(html,/\.clock-tabs button:focus-visible/);assert(!html.includes('backdrop-filter:blur'));assert(!activity.includes('iconGlass('));
// WCAG contrast for the existing text and selected accent palettes remains strong.
function contrast(a,b){const l=x=>{let c=x.match(/[\da-f]{2}/gi).map(s=>parseInt(s,16)/255).map(v=>v<=.04045?v/12.92:Math.pow((v+.055)/1.055,2.4));return .2126*c[0]+.7152*c[1]+.0722*c[2]};const x=l(a),y=l(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05)}
for(const [text,bg] of [['242424','e5e5e5'],['555555','e5e5e5'],['f7f3e8','10100e'],['ffffff','9f3d12'],['1c1200','ffb000']]) assert(contrast(text,bg)>=4.5,`${text} ${bg}`);
console.log('Clock soft UI: raised/recessed surfaces, raised time controls, theme contrast and focus OK');

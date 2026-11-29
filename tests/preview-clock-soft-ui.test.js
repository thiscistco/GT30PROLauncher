// Opaque neumorphism in Clock only, with accessible state distinctions and preserved controls.
const fs=require('fs'),assert=require('assert');
const html=fs.readFileSync('preview/index.html','utf8');
const activity=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8');
const surface=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockSurfaceDrawable.java','utf8');
const icon=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockIconDrawable.java','utf8');
const hud=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockHudView.java','utf8');
for(const x of ['soft(tabsScroll,ui.card,false,true)','soft(item,ui.control,active,!active)','soft(box,ui.card,false,true)','soft(row,ui.card,false,true)','soft(alarmEditor,ui.event,false,true)','soft(display,ui.card,true,true)','soft(selectionBand,ui.control,true,true)','soft(band,ui.control,true,true)','soft(lap,ui.card,false,true)','soft(value,ui.control,true,true)','soft(add,ui.control,false,true)','soft(v,ui.control,false,true)','clockDialog()']) assert(activity.includes(x),x);
assert.match(activity,/android\.R\.attr\.state_pressed/);assert.match(activity,/bg\(color,true,outline\)/);assert.match(activity,/setLayerType\(View\.LAYER_TYPE_SOFTWARE/);
assert.match(activity,/button\.setBackgroundColor\(Color\.TRANSPARENT\); timeIcon\(button\)/);assert.match(activity,/timerPlay\.setImageResource\(running \?[\s\S]*?timeIcon\(timerPlay\)/);
assert.match(icon,/canvas\.translate\(offset,offset\); shadow\.draw/);assert.match(icon,/canvas\.translate\(-offset,-offset\); light\.draw/);assert.match(icon,/ink\.draw\(canvas\)/);
assert.match(surface,/setShadowLayer\(blur,-offset,-offset,light\)/);assert.match(surface,/setShadowLayer\(blur,offset,offset,shadow\)/);assert.match(surface,/Path\.FillType\.EVEN_ODD/);assert.match(surface,/canvas\.clipPath\(clip\)/);assert.match(surface,/dark \? Color\.WHITE/);
assert.match(hud,/ClockSurfaceDrawable\.drawPlate\(canvas,frame/);assert.match(hud,/ClockSurfaceDrawable\.drawPlate\(canvas,dial/);assert.match(hud,/innerRadius,card,dark,true/);
for(const css of ['--clock-raised:','--clock-inset:','--clock-icon-shadow:', '#clockPage .clock-hud { box-shadow:var(--clock-raised)', '#clockPage .clock-tabs button.active { background:var(--app-control); box-shadow:var(--clock-inset); border:0;', '#clockPage :is(.clock-entry,.alarm-form) { box-shadow:var(--clock-raised)', '#clockPage .alarm-wheels::before, #clockPage select { box-shadow:var(--clock-inset)', '#clockPage .alarm-switch-track { box-shadow:var(--clock-inset)', '#clockPage .clock-time-row .clock-control { background:transparent; border:0; box-shadow:none;', '#clockPage .clock-time-row .clock-control .calendar-action-icon { filter:var(--clock-icon-shadow)']) assert(html.includes(css),css);
assert.match(html,/#clockPage\[data-theme="dark"\] \{ --clock-raised:/);assert.match(html,/\.clock-tabs button:focus-visible/);assert(!html.includes('backdrop-filter:blur'));assert(!activity.includes('iconGlass('));
// WCAG contrast for the existing text and selected accent palettes remains strong.
function contrast(a,b){const l=x=>{let c=x.match(/[\da-f]{2}/gi).map(s=>parseInt(s,16)/255).map(v=>v<=.04045?v/12.92:Math.pow((v+.055)/1.055,2.4));return .2126*c[0]+.7152*c[1]+.0722*c[2]};const x=l(a),y=l(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05)}
for(const [text,bg] of [['28231f','fffcf5'],['f7f3e8','10100e'],['ffffff','9f3d12'],['1c1200','ffb000']]) assert(contrast(text,bg)>=4.5,`${text} ${bg}`);
console.log('Clock soft UI: raised/recessed surfaces, no time-icon boxes, theme contrast and focus OK');

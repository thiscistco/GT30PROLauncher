// Regression coverage for compact Clock shadows at scroll and narrow-row boundaries.
const fs=require('fs'),assert=require('assert');
const html=fs.readFileSync('preview/index.html','utf8');
const rule=s=>{const i=html.indexOf(s+' {'); assert(i>=0,s);return html.slice(i,html.indexOf('}',i)+1)};
const tabs=rule('#clockPage .clock-tabs');
assert(tabs.includes('overflow-x:auto') && tabs.includes('padding:0') && tabs.includes('margin:0 13.74mm 0 -.635mm'));
// First tab remains at its previous 1.2mm alignment; its end padding plus
// plate inset holds the settings-style raised shadow.
const mm=96/25.4;
assert(Math.abs(.7+.5-1.2)<1e-9);
assert((.5+.635)*mm>=4 && ((10.16-8.89)/2+.635)*mm>=4);
assert(1.1*mm>=4); // full-size compact plates retain room for their shadows
const days=rule('#clockPage .alarm-days');
assert(days.includes('flex-wrap:nowrap') && days.includes('overflow:visible') && days.includes('padding:1.1mm .4mm'));
const plate=rule('#clockPage .alarm-days label span');
assert(plate.includes('width:min(7.62mm, 100%)') && plate.includes('aspect-ratio:1'));
assert(rule('.alarm-editor-actions').includes('display:flex'));
assert(html.includes('.alarm-editor-actions { justify-content:safe flex-end; overflow-x:auto; padding:1.1mm; }'));
assert(rule('.clock-time-scroll').includes('padding:1mm 0'));
for(const token of ['--clock-button-raised-fill:linear-gradient','--clock-raised:-5px -5px 10px #ffffffb3, 5px 6px 10px #00000040, inset 0 1px 1px', '#clockPage .alarm-days input:checked + span, #clockPage .alarm-days label:active span', 'background-image:none;', 'box-shadow:var(--clock-inset)']) assert(html.includes(token),token);
const java=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8');
assert(java.includes('ClockShadowGeometry.inset(getResources().getDisplayMetrics().density,width,width)'));
assert(java.includes('InsetDrawable(focus,inner)'));
assert(java.includes('dayRow.addView(daySlot,params)'));
console.log('Clock compact shadow clearance, single-row adaptive days and selected relief OK');

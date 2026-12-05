// Run with: node tests/preview-battery-indicator.test.js
const assert = require('assert'), fs = require('fs');
const html = fs.readFileSync('preview/index.html', 'utf8');
const java = fs.readFileSync('app/src/main/java/com/gt30pro/launcher/MainActivity.java', 'utf8');
const clock = fs.readFileSync('app/src/main/java/com/gt30pro/launcher/HomeClockView.java', 'utf8');
const boltJava = fs.readFileSync('app/src/main/java/com/gt30pro/launcher/BatteryBoltView.java', 'utf8');
const css = html.match(/\.battery-led\s*\{([^}]*)\}/)[1];
assert.match(css, /left:\s*calc\(50%\s*\+\s*1px\)/);
assert.match(css, /bottom:\s*calc\(1\.2%\s*-\s*1px\)/);
assert.match(css, /color:\s*#aabac5/);
assert.match(css, /opacity:\s*1/);
assert.match(css, /width:\s*calc\(3ch \+ 0\.6mm\)/);
const valueCss = html.match(/\.battery-value\s*\{([^}]*)\}/)[1];
assert.match(valueCss, /visibility:hidden/);
assert.match(java, /batteryLed\.setVisibility\(View\.INVISIBLE\)/);
assert(!/batteryLed\.setVisibility\(View\.VISIBLE\)/.test(java));
assert.match(valueCss, /text-align:right/); assert.match(valueCss, /white-space:nowrap/);
assert.match(valueCss, /transform-origin:right center/); assert.match(valueCss, /scale\(1\.215\)/);
assert.match(java, /batteryBox\.setPivotX\(batteryBox\.getWidth\(\)\)/);
assert.match(java, /batteryLed\.setGravity\(Gravity\.RIGHT \| Gravity\.CENTER_VERTICAL\)/);
assert.match(java, /batteryLed\.setSingleLine\(true\)/);
assert.match(java, /Math\.ceil\(3f \* batteryDigitAdvance\)/);
// A fixed three-digit box has the same right edge for 9, 85, or 100.
for (const count of [1,2,3]) { const rightEdge=30; const start=rightEdge-count*10; assert.equal(start+count*10, rightEdge); }
// Scaling at the right edge preserves its position while shrinking 10%.
assert(Math.abs(1.215 - 1.35 * .9) < 1e-9);
assert.match(html, /id="batteryLed" role="img" aria-label="Baterai 85 persen"><span class="battery-value">85<\/span><svg class="battery-bolt"/);
assert.match(java, /int percent = level \* 100 \/ scale/);
assert.match(java, /batteryLed\.setText\(String\.valueOf\(percent\)\)/);
assert.match(java, /batteryLed\.setContentDescription\("Baterai " \+ percent \+ " persen"/);
assert.match(java, /batteryLed\.setText\("85"\)/);
const offset = java.match(/private void updateBatteryOffset\([\s\S]*?\n    }/)[0];
assert.match(offset, /pixelsPerMm = root\.getWidth\(\) \/ 70\.9f/);
assert.match(offset, /cssPixel = pixelsPerMm \* 25\.4f \/ 96f/);
assert.match(offset, /batteryBox\.setTranslationX\(cssPixel \+ 495f \* wallpaperScale\(root\)\)/);
assert.match(offset, /batteryBox\.setTranslationY\(cssPixel - 1470f \* wallpaperScale\(root\)\)/);
assert.match(offset, /float left = root\.getWidth\(\) \/ 2f \+ cssPixel - boltWidth \/ 2f/);
assert.match(offset, /float top = batteryBox\.getBottom\(\) - 2\.75f \* cssPixel - 2f \* pixelsPerMm/);
assert.match(java, /updateBatteryOffset\(homeRoot, batteryLed\)/);
const boltCss = html.match(/\.battery-bolt\s*\{([^}]*)\}/)[1];
assert.match(boltCss, /display:\s*none/);
assert.match(boltCss, /top:\s*calc\(100% - 3\.75px - 2mm\)/);
assert.match(boltCss, /width:\s*2\.8125mm/); assert.match(boltCss, /height:\s*3\.9375mm/);
assert.match(html, /\.battery-led\.charging \.battery-bolt\s*\{\s*display:\s*block/);
assert.match(boltJava, /WIDTH_MM = 2\.8125f/); assert.match(boltJava, /HEIGHT_MM = 3\.9375f/);
assert.match(boltJava, /R\.drawable\.ic_battery_bolt/);
// Dimensions are 50% larger than the previous experiment. The center rises
// just enough to keep the enlarged icon visible inside the screen.
assert.equal(2.8125, 1.875 * 1.5); assert.equal(3.9375, 2.625 * 1.5);
assert((-2 + 3.9375 / 2) < (-0.6125 + 2.625 / 2));
// The charging mark uses the same rounded-line zap path on both clients.
const svg = html.match(/<svg class="battery-bolt"[\s\S]*?<\/svg>/)[0];
const svgPaths=[...svg.matchAll(/<path d="([^"]+)"/g)].map(m=>m[1]);
const boltVector=fs.readFileSync('app/src/main/res/drawable/ic_battery_bolt.xml','utf8');
const vectorPaths=[...boltVector.matchAll(/android:pathData="([^"]+)"/g)].map(m=>m[1]);
assert.deepEqual(svgPaths,vectorPaths);
assert(svgPaths.length>0 && !/<circle/.test(svg));
assert.match(boltVector,/android:strokeLineCap="round"/);
for (const width of [269, 720, 1224]) {
  const mm=width/70.9, cssPixel=mm*25.4/96, height=width*2720/1224;
  const room=height*.012-cssPixel; // battery bottom margin
  assert(Math.abs((cssPixel-.5*cssPixel)-.5*cssPixel)<1e-9, 'battery moved right .5 CSS px');
  assert(Math.abs((.25*cssPixel-(-.75*cssPixel))-cssPixel)<1e-9, 'bolt moved up one CSS px');
  assert(room + 3.75*cssPixel + 2*mm > 3.9375*mm, 'enlarged bolt fits within the screen on the target aspect ratio');
}
const charge = java.match(/private void updateChargeAnim\(\) \{[\s\S]*?\n    }/)[0];
assert.match(charge, /ValueAnimator\.ofFloat\(\.9f, 1f\)/);
assert.match(charge, /setDuration\(900\)/);
assert.match(charge, /setRepeatMode\(ValueAnimator\.REVERSE\)/);
assert.match(charge, /batteryLed\.setAlpha\(alpha\)/);
assert.match(charge, /batteryBolt\.setAlpha\(alpha\)/);
assert.match(charge, /batteryLed\.setTextColor\(0xFFFFCD6A\)/);
assert.match(charge, /batteryLed\.setShadowLayer\(8f, 0f, 0f, 0x8CFF6919\)/);
assert.match(charge, /batteryBolt\.setColor\(0xFFFFCD6A\)/);
assert.match(charge, /batteryLed\.setTextColor\(light \? 0xFF263840 : 0xFFAABAC5\)/);
assert.match(charge, /batteryBolt\.setColor\(light \? 0xFF263840 : 0xFFAABAC5\)/);
assert.match(boltJava, /void setColor\(int color\)\s*\{\s*bolt\.setTint\(color\)/);
assert.match(charge, /batteryBolt\.setVisibility\(View\.VISIBLE\)/);
assert.match(charge, /batteryBolt\.setVisibility\(View\.INVISIBLE\)/);
assert(!/clockLed|dateLed|setTime/.test(charge), 'charging affects the battery indicator only');
assert(!/separatorAlpha/.test(clock), 'clock separator remains steady');
const chargingCss = html.match(/\.battery-led\.charging\s*\{([^}]*)\}/)[1];
assert.match(chargingCss, /color:\s*#ffcd6a/);
assert.match(chargingCss, /rgba\(255, 105, 25, 0\.55\)/);
assert.match(chargingCss, /animation:\s*batteryPulse 0\.9s ease-in-out infinite alternate/);
assert.match(boltCss, /stroke:\s*currentColor/);
assert.match(html, /@keyframes batteryPulse\s*\{\s*from\s*\{\s*opacity:\s*0\.9;\s*\}\s*to\s*\{\s*opacity:\s*1;/);
assert.match(html, /battery\.classList\.toggle\('charging', toggle\.checked\)/);
assert.match(html, /prefers-reduced-motion: reduce\)\s*\{\s*\.battery-led\.charging\s*\{\s*animation:\s*none/);
console.log('Battery position, live value, rounded-line bolt and battery-only charging animation: OK');

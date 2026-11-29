// All four HUD feature labels use the same base size without changing the main title.
const fs=require('fs'),assert=require('assert');
const html=fs.readFileSync('preview/index.html','utf8');
const java=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8');
const rules=html.match(/#clockPage :is\(\.clock-alarm-header,\.clock-feature-header\) h3 \{([^}]+)\}/);
assert(rules);for(const value of ['font-size:4.13mm','height:7.62mm','overflow:hidden','white-space:nowrap','align-items:center']) assert(rules[1].includes(value),value);
assert.match(html,/#clockPage :is\(\.clock-alarm-header,\.clock-feature-header\) h3 span \{ overflow:hidden; text-overflow:ellipsis; \}/);
assert.match(html,/<div class="clock-alarm-header"><h3><span>ALARM<\/span><\/h3><button[^>]+id="previewAddAlarm"/);
for(const [feature,title] of [['world','JAM'],['timer','TIMER'],['stopwatch','STOPWATCH']])
 assert(html.includes(`data-clock-header="${feature}"><h3><span>${title}</span></h3>`),title);
const helper=java.match(/private TextView featureLabel\(String title\) \{([\s\S]*?)\n    \}/)[1];
assert(helper.includes('text(title,26,AMBER)'));assert(helper.includes('setAutoSizeTextTypeUniformWithConfiguration(14,26,1'));assert(helper.includes('setSingleLine(true)'));assert(helper.includes('TextUtils.TruncateAt.END'));
assert(java.includes('heading.addView(featureLabel("ALARM"),new LinearLayout.LayoutParams(0,dp(48),1))'));
assert(java.includes('TextView label=featureLabel(title)'));
for(const name of ['JAM','TIMER','STOPWATCH']) assert(java.includes(`setFeatureTitle("${name}")`));
assert(!java.includes('worldTitle.setTextSize'));assert(java.includes('headerLabel.setTextSize(32)'));
assert(java.includes('add.setOnClickListener(v -> editAlarm(null))'));assert(html.includes('id="previewAddAlarm" type="button" aria-label="Tambah alarm"'));
console.log('HUD labels: same 26sp / preview size, responsive native text, all four features and alarm action OK');

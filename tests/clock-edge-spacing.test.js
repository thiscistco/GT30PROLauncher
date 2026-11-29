const fs=require('fs'),assert=require('assert');
const java=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/ClockActivity.java','utf8');
assert(java.includes('header.getChildAt(0).setOnClickListener(v -> { hideTimerKeyboard(); finish(); });'));
assert(java.includes('alarmEditorScroll.setFillViewport(true)'));
assert(java.includes('editorScrollParams.setMargins(dp(8),dp(64),dp(8),dp(4))'));
assert(java.includes('closeParams.topMargin=dp(8)'));
assert.equal((java.match(/alarmEditor\.setPadding\(dp\(8\),dp\(8\),dp\(8\),dp\(4\)\)/g)||[]).length,2);
assert.equal((java.match(/alarmEditor\.addView\(new View\(this\),new LinearLayout\.LayoutParams\(1,0,1\)\)/g)||[]).length,2);
// Both city rows and timer buttons start at the content top and have the same drawable inset.
assert(java.includes('content.setPadding(0, dp(8), 0, dp(20))'));
assert(java.includes('content.addView(timerRow,new LinearLayout.LayoutParams(-1,dp(48)))'));
assert(java.includes('content.addView(worldList); lastWorldSecond=-1; updateWorld()'));
console.log('Native direct header exit and balanced editor/timer geometry OK');

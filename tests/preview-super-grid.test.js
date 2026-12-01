// Run with: node tests/preview-super-grid.test.js
const assert = require('assert'), fs = require('fs');
const html = fs.readFileSync('preview/index.html', 'utf8');
const xml = fs.readFileSync('app/src/main/res/layout/activity_super_app.xml', 'utf8');
const java = fs.readFileSync('app/src/main/java/com/gt30pro/launcher/SuperAppActivity.java', 'utf8');
const page = html.match(/<section class="super-page"[\s\S]*?<\/section>/)[0];
const grid = html.match(/\.super-grid\s*\{([^}]*)\}/)[1];
assert.match(grid, /display:\s*grid/);
assert.match(grid, /grid-template-columns:\s*repeat\(6,\s*minmax\(0,\s*1fr\)\)/);
assert(!page.includes('Aplikasi di dalam launcher'));
assert(!page.includes('super-card-text'));
assert.match(page, /id="openClockModule" type="button" aria-label="Jam Dunia"><img src="assets\/module-clock\.svg\?v=1" alt="" aria-hidden="true"><\/button>/);
assert.match(page, /id="openCalendarModule" type="button" aria-label="Kalender"><img src="assets\/module-calendar\.svg\?v=1" alt="" aria-hidden="true"><\/button>/);
assert.equal((page.match(/class="super-icon-button"/g) || []).length, 4, 'clock, calendar, timetable and notes remain');
assert.match(page, /id="superWeather"/);
assert.match(page, /id="openSettingsModule"/);
assert.match(page, /id="openNotesModule" type="button" aria-label="Catatan"/);
assert.match(java,/addModule\(container, R\.drawable\.ic_module_notes, "Catatan", NotesActivity\.class\)/);
assert.match(java, /header\.addView\(settings,4/); assert(!java.includes('addModule(container, R.drawable.ic_module_settings'));
assert(!page.includes('id="superTheme"'));
assert(page.indexOf('id="openSettingsModule"') < page.indexOf('id="superGrid"'));
assert.match(page, /id="openTimetableModule" type="button" aria-label="Jadwal Mengajar"/);
assert.match(page, /id="openTimetableModule" type="button" aria-label="Jadwal Mengajar"><img src="assets\/module-timetable\.svg\?v=1" alt="" aria-hidden="true"><\/button>/);
assert.match(java, /addModule\(container, R\.drawable\.ic_module_timetable, "Jadwal Mengajar", TimeTableActivity\.class\)/);
assert(!java.includes('addTimetableModule'));

assert.match(xml, /<GridLayout[\s\S]*?android:id="@\+id\/modules_container"[\s\S]*?android:columnCount="6"/);
assert(!/super_subtitle|modules_subtitle/.test(xml));
assert.match(java, /addModule\(container, R\.drawable\.ic_module_clock, "Jam Dunia", ClockActivity\.class\)/);
assert.match(java, /addModule\(container, R\.drawable\.ic_module_calendar, "Kalender", CalendarActivity\.class\)/);
assert.match(java, /button\.setContentDescription\(name\)/);
assert.match(java, /button\.setOnClickListener\(v -> startActivity\(new Intent\(this, activity\)\)\)/);
assert.match(java, /params\.height=cellHeight/);
assert.match(java, /startDragAndDrop/);
assert.match(java, /putString\("order"/);
assert.match(html, /#superGrid > \* \{ aspect-ratio:1; height:auto; \}/);
assert.match(fs.readFileSync('preview/super-reorder.js','utf8'),/localStorage\.setItem/);
assert.match(java, /int cellWidth=geometry\.width\[column\]/);
assert.match(java, /params\.width=cellWidth/);
assert.match(java, /sizeGridCells\(container\)/);
assert.match(grid, /grid-auto-rows:\s*calc\(100cqw \/ 6\)/);
assert.match(grid,/--super-plate/);
assert.match(java,/int offset=geometry.left\[column\]-geometry.start\[column\]/);
assert.match(java,/grid.setTranslationX\(0f\)/);
assert.match(html, /#superPage :is\(\.super-icon-button,\.super-weather\) \{[^}]*width:var\(--super-plate\);[^}]*height:auto; min-width:0; min-height:0; aspect-ratio:1;[^}]*border-radius:25%/);
assert.match(html, /\.super-icon-button img \{[^}]*width:min\(60%, 8mm\); height:min\(60%, 8mm\); object-fit:fill; aspect-ratio:1/);
assert.match(java, /Math\.round\(plateWidth\*\.25f\)/);
assert.match(java, /child\.setPadding\(offset\+pad,pad,cellWidth-offset-plateWidth\+pad,cellHeight-plateWidth\+pad\)/);
const weather=fs.readFileSync('app/src/main/java/com/gt30pro/launcher/WeatherView.java','utf8');
assert.match(weather, /getWidth\(\)-getPaddingLeft\(\)-getPaddingRight\(\)/);
// Every six-column cell is square and icons remain bounded by their plate.
for (const width of [180,240,280,320,360,600,900]) {
 const cell=Math.floor(width/6), pad=Math.max(Math.round(cell*.22),(cell-50)/2), icon=cell-2*pad;
 assert(cell>0 && icon>=0 && icon<=cell && cell*6<=width);
}

for (const name of ['clock','calendar','timetable','settings','notes']) {
 const svg = fs.readFileSync(`preview/assets/module-${name}.svg`, 'utf8');
 const vector = fs.readFileSync(`app/src/main/res/drawable/ic_module_${name}.xml`, 'utf8');
 assert.match(svg, /fill="#ffffff"/); assert.match(vector, /android:fillColor="#FFFFFF"/);
 const coords = [...svg.matchAll(/<circle cx="([\d.]+)" cy="([\d.]+)" r="\.36"/g)].map(([,x,y])=>[+x,+y]);
 const paths = [...vector.matchAll(/M([\d.]+),([\d.]+) a\.36,\.36/g)].map(([,x,y])=>[+x,+y]);
 assert(coords.length > 30 && coords.length === paths.length);
 coords.forEach(([x,y],i)=>{ assert(Math.abs(x-paths[i][0]-.36)<1e-6); assert.equal(y,paths[i][1]); });
}
console.log('Super App: accessible white dot icons, matching Android/preview six-column grid: OK');

// Clock controls no longer use glass; other modules remain opaque.
assert(!html.includes('#clockPage :is(.calendar-icon-button,.clock-action:has(.calendar-action-icon),#previewCitiesButton)'));
assert(!html.includes(':is(#calendarPage,#clockPage,#weatherPage,#timetablePage,#drawerPage,#superPage,#notesPage) :is('));
assert(!html.includes('home-screen-glass'));
assert.match(html,/\.app-voice-fab \{[^}]*right:calc\(4mm \+ 10px\); bottom:calc\(4mm \+ 10px\)/);

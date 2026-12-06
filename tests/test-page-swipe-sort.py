from pathlib import Path
r=Path(__file__).resolve().parents[1];j=r/'app/src/main/java/com/gt30pro/launcher'
s=(j/'SuperAppActivity.java').read_text();d=(j/'AppDrawerActivity.java').read_text();g=(j/'PageSwipeActivity.java').read_text();h=(r/'preview/index.html').read_text()
for code in (s,d):
 assert 'extends PageSwipeActivity' in code and 'switchPageBySwipe()' in code, code
 # Sort toggle removed: the shared drawer list is alphabetical.
 assert 'toggleSort()' not in code and 'ic_sort_alpha' not in code
surface=(j/'InstalledDrawerSurface.java').read_text()
assert 'super_app' in (j/'ModuleGridSurface.java').read_text() and 'launcher_favorites' in surface
assert 'favorite_first' not in d and 'setOnItemLongClickListener' in surface
for token in ('page_switch_header','getLocationOnScreen','drawer_voice_dock','super_voice_dock','ACTION_CANCEL','ACTION_POINTER_DOWN','getLongPressTimeout()', 'dy*1.5f','isDrawerPage()?-1:1'):
 assert token in g,token
assert 'id="superSortDialog"' not in h and '<select id="drawerSort"' not in h
print('Native directional swipe boundaries, cancellation and persistent module ordering OK')

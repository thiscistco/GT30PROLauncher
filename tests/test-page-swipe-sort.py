from pathlib import Path
r=Path(__file__).resolve().parents[1];j=r/'app/src/main/java/com/gt30pro/launcher'
s=(j/'SuperAppActivity.java').read_text();d=(j/'AppDrawerActivity.java').read_text();g=(j/'PageSwipeActivity.java').read_text();h=(r/'preview/index.html').read_text()
for code in (s,d):
 assert 'extends PageSwipeActivity' in code and 'switchPageBySwipe()' in code and 'toggleSort()' in code
 assert 'ic_sort_alpha' in code and 'ic_sort_favorite' in code and 'private void showSort()' not in code
assert 'super_app",MODE_PRIVATE' in s and 'getPreferences(MODE_PRIVATE)' in d
assert 'favorite_first' not in d and 'setOnLongClickListener' in d and 'confirmResetUsage()' in d
for token in ('page_switch_header','getLocationOnScreen','drawer_voice_dock','super_voice_dock','ACTION_CANCEL','ACTION_POINTER_DOWN','getLongPressTimeout()', 'dy*1.5f','this instanceof SuperAppActivity?1:-1'):
 assert token in g,token
assert 'id="superSortDialog"' not in h and '<select id="drawerSort"' not in h
print('Native directional swipe boundaries, cancellation and independent persistent sort wiring OK')

from pathlib import Path
root=Path(__file__).resolve().parents[1];java=root/'app/src/main/java/com/gt30pro/launcher';ui=(java/'AppUi.java').read_text();draw=(java/'ClockSurfaceDrawable.java').read_text();css=(root/'preview/index.html').read_text();tokens=(java/'SharedThemeTokens.java').read_text();token_css=(root/'preview/theme-tokens.css').read_text()
for name in ('SuperAppActivity','WeatherActivity'):
    assert 'ui = new AppUi(this,true)' in (java/(name+'.java')).read_text()
for name in ('ClockActivity','CalendarActivity','AppDrawerActivity','NotesActivity','TimeTableActivity','LauncherSettingsActivity'):
    assert 'new AppUi(this)' in (java/(name+'.java')).read_text()
assert 'AppUi(Context context) { this(context, !(context instanceof MainActivity || context instanceof FarmEditorActivity)); }' in ui
assert 'new ClockSurfaceDrawable(density,color,dark,true,outline,cornerDp,gradient,true,raisedGradient)' in ui
assert 'new ClockSurfaceDrawable(density,color,dark,recessed,outline,cornerDp,gradient,true,raisedGradient)' in ui
assert 'refinedFocusSurface' in ui and 'new SoftFocusDrawable' in ui
assert 'ClockShadowGeometry.refinedBlur(shadowInset)' in draw and 'ClockShadowGeometry.refinedOffset(shadowInset)' in draw
for hex in ('292d32','30353c','f5f6f8','d4d7dd','e5e5e5','e9eaec','20242b','484d55'):
    assert f'#{hex}' in token_css and '0xFF'+hex.upper() in tokens
assert '#weatherPage #weatherHours .weather-hour { background:transparent; box-shadow:none; border:0; }' in css
assert 'if(refined)' in ui and 'View.LAYER_TYPE_NONE : View.LAYER_TYPE_SOFTWARE' in ui
print('Shared refined native/preview palettes, focus and weather layout OK')

def lum(hexcolor):
    values=[int(hexcolor[i:i+2],16)/255 for i in (0,2,4)]
    values=[v/12.92 if v<=.04045 else ((v+.055)/1.055)**2.4 for v in values]
    return sum(a*b for a,b in zip(values,(.2126,.7152,.0722)))
def contrast(a,b):
    x,y=sorted((lum(a),lum(b)));return (y+.05)/(x+.05)
for fg in ('20242b','484d55','9f3d12'):
    for bg in ('e5e5e5','e9eaec','e1e3e6','f2f3f5'): assert contrast(fg,bg)>=4.5,(fg,bg,contrast(fg,bg))
for fg in ('f5f6f8','d4d7dd','ffb000'):
    for bg in ('292d32','30353c','3b4048','2a2e34'): assert contrast(fg,bg)>=4.5,(fg,bg,contrast(fg,bg))
print('Pilot text and accent contrast across both gradients at least 4.5:1')

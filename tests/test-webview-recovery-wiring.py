from pathlib import Path
r=Path(__file__).resolve().parents[1]
j=r/'app/src/main/java/com/gt30pro/launcher'
for name in ('AppDrawerActivity','SuperAppActivity','FarmEditorActivity'):
    s=(j/(name+'.java')).read_text()
    assert 'onRenderProcessGone' in s, name+' handles renderer exit'
    assert 'WebViewRecovery.handle(view' in s, name+' delegates safe renderer cleanup'
    assert 'rendererGone=true' in s and 'recover' in s, name+' schedules recovery'
    assert 'recreate()' in s, name+' recreates the page after renderer loss'
    assert 'resumed' in s, name+' defers background recovery until resume'
for name,field in (('AppDrawerActivity','sharedDrawer'),('SuperAppActivity','sharedSuper'),('FarmEditorActivity','web')):
    s=(j/(name+'.java')).read_text()
    assert field+'=null;' in s, name+' drops the dead WebView reference'
print('All launcher WebViews handle renderer loss with cleanup and lifecycle-safe recovery')

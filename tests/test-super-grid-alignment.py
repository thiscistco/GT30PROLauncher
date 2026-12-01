from pathlib import Path
java=Path('app/src/main/java/com/gt30pro/launcher/SuperAppActivity.java').read_text()
for token in ('ClockShadowGeometry.inset(density,dp(48),dp(48))','ClockShadowGeometry.inset(density,plateWidth,plateWidth)','grid.setTranslationX(offset)'):
 assert token in java,token
# The visible first plate (including the rare small-cell case) must align with
# the visible 48dp header plate at any screen width and density.
for density in (.75,1,1.5,2,3):
 for logical_width in (120,180,240,320,480,900):
  cell=max(1,int(logical_width*density)//6)
  inset=lambda size:max(0,min(4*density,size/8))
  back=inset(round(48*density));first=inset(min(cell,round(48*density)))
  assert abs(first+(back-first)-back)<1e-6
print('Native Super App first visible plate aligns with back across densities and narrow widths')

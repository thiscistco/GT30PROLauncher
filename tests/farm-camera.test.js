const assert=require('node:assert/strict'),C=require('../preview/farm-camera.js');
assert.deepEqual([C.WIDTH,C.HEIGHT,C.TILE,C.WORLD],[1224,2720,256,25600]);assert.deepEqual(C.ZOOMS,[.1,.2,.3,.4,.5,.6,.7,.8,.9,1,2,3,4,5,6,7,8,9,10]);
let c={x:0,y:0,zoom:.5,tilt:40};C.center(c,50,50);assert.deepEqual(C.cell(c,C.WIDTH/2,C.HEIGHT/2),{x:50,y:50});
for(const angle of [0,20,40,60])for(const zoom of C.ZOOMS){c.zoom=zoom;c.tilt=angle;for(const [x,y] of [[0,0],[50,50],[99,99]]){C.center(c,x,y);let pt=C.project(c,(x+.5)*C.TILE,(y+.5)*C.TILE);assert(pt.x>=0&&pt.x<=C.WIDTH&&pt.y>=0&&pt.y<=C.HEIGHT,JSON.stringify({angle,zoom,x,y,pt,c}));assert.deepEqual(C.cell(c,pt.x,pt.y),{x,y});let v=C.visible(c);assert(x>=v.left&&x<v.right&&y>=v.top&&y<v.bottom);}}
c={x:0,y:0,zoom:1,tilt:20};C.center(c,50,50);let center=()=>({x:c.x+C.spans(c).width/2,y:c.y+C.spans(c).height/2});let before=center();C.tilt(c,60);let after=center();assert(Math.abs(before.x-after.x)<=1&&Math.abs(before.y-after.y)<=1);before=center();C.zoom(c,3);after=center();assert(Math.abs(before.x-after.x)<=1&&Math.abs(before.y-after.y)<=1);let old=c.tilt;C.tilt(c,61);assert.equal(c.tilt,old);let z=c.zoom;C.zoom(c,999);assert.equal(c.zoom,z);
for(const angle of [0,20,40,60]){c={x:100,y:100,zoom:.5,tilt:angle};let flat=C.project(c,300,400,0),high=C.project(c,300,400,2);assert(Math.abs((flat.y-high.y)-C.heightOffset(c,2))<1e-9);assert(Math.abs(C.heightOffset(c,2)-128*Math.sin(angle*Math.PI/180))<1e-9);}
// When the viewport exceeds the map, it is centered with symmetric margins.
c={x:0,y:0,zoom:.1,tilt:60};C.normalize(c);assert(c.y<0);assert(Math.abs((C.WORLD-2*c.y)-C.spans(c).height)<=1);
console.log('Farm camera: 256px tiles, 0.1–10× zoom, tilt projection and inverse hit tests OK');

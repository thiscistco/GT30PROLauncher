/* Logical viewport for the GT 30 Pro. Browser scaling is not a physical-device measurement. */
(function(root,factory){if(typeof module==='object'&&module.exports)module.exports=factory();else root.FarmCamera=factory();})(typeof globalThis!=='undefined'?globalThis:this,function(){
  'use strict';
  var WIDTH=1224,HEIGHT=2720,TILE=256,WORLD=25600,ZOOMS=[0.1,0.2,0.3,0.4,0.5,0.6,0.7,0.8,0.9,1,2,3,4,5,6,7,8,9,10],MIN_TILT=0,MAX_TILT=60;
  function clamp(v,min,max){return Math.max(min,Math.min(max,v));}
  function factor(c){return Math.cos(clamp(Number.isFinite(c.tilt)?c.tilt:40,MIN_TILT,MAX_TILT)*Math.PI/180);}
  function spans(c){return {width:WIDTH/c.zoom,height:HEIGHT/(c.zoom*factor(c))};}
  function bound(v,span){return span>=WORLD?Math.round((WORLD-span)/2):clamp(Math.round(v),0,Math.floor(WORLD-span));}
  function normalize(c){var s=spans(c);c.x=bound(c.x,s.width);c.y=bound(c.y,s.height);return c;}
  function center(c,x,y){var s=spans(c);c.x=x*TILE+TILE/2-s.width/2;c.y=y*TILE+TILE/2-s.height/2;return normalize(c);}
  function zoom(c,z){if(ZOOMS.indexOf(z)<0)return c;var s=spans(c),cx=c.x+s.width/2,cy=c.y+s.height/2;c.zoom=z;s=spans(c);c.x=cx-s.width/2;c.y=cy-s.height/2;return normalize(c);}
  function tilt(c,angle){if(!Number.isFinite(angle)||angle<MIN_TILT||angle>MAX_TILT)return c;var s=spans(c),cx=c.x+s.width/2,cy=c.y+s.height/2;c.tilt=angle;s=spans(c);c.x=cx-s.width/2;c.y=cy-s.height/2;return normalize(c);}
  function shift(c,dx,dy){c.x+=dx;c.y+=dy;return normalize(c);}
  function cell(c,sx,sy){return {x:Math.floor((c.x+sx/c.zoom)/TILE),y:Math.floor((c.y+sy/(c.zoom*factor(c)))/TILE)};}
  function heightOffset(c,level){return (level||0)*(TILE/2)*c.zoom*Math.sin(clamp(Number.isFinite(c.tilt)?c.tilt:40,MIN_TILT,MAX_TILT)*Math.PI/180);}
  function project(c,x,y,level){return {x:(x-c.x)*c.zoom,y:(y-c.y)*c.zoom*factor(c)-heightOffset(c,level)};}
  function visible(c){var s=spans(c);return {left:clamp(Math.floor(c.x/TILE),0,100),top:clamp(Math.floor(c.y/TILE),0,100),right:clamp(Math.ceil((c.x+s.width)/TILE),0,100),bottom:clamp(Math.ceil((c.y+s.height)/TILE),0,100)};}
  return {WIDTH:WIDTH,HEIGHT:HEIGHT,TILE:TILE,WORLD:WORLD,ZOOMS:ZOOMS,MIN_TILT:MIN_TILT,MAX_TILT:MAX_TILT,factor:factor,spans:spans,normalize:normalize,center:center,zoom:zoom,tilt:tilt,shift:shift,cell:cell,project:project,heightOffset:heightOffset,visible:visible};
});

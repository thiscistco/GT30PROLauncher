/* The reference-derived 360px character is drawn inside one map tile.
   Directional images and simple frame gestures provide preview animation. */
(function(root,factory){if(typeof module==='object'&&module.exports)module.exports=factory();else root.FarmCharacter=factory();})(typeof globalThis!=='undefined'?globalThis:this,function(){
  'use strict';
  // Small matching fallback, used only if an image cannot be loaded.
  function drawFallback(g,p,pose){
    pose=pose||{};var dir=pose.direction||'down',walk=pose.type==='walk',frame=Math.floor(pose.frame||0)%4,bob=walk&&frame%2?1:0;
    var black='#242424',hair='#303030',skin='#dedede',shirt='#777777',blue='#999999',shoe='#555555';
    function r(c,x,y,w,h){g.fillStyle=c;g.fillRect(x,y+bob,w,h);}
    r(black,20,49+(walk&&frame===1?2:0),10,7);r(black,34,49+(walk&&frame===3?2:0),10,7);
    r(shoe,21,50+(walk&&frame===1?2:0),8,4);r(shoe,35,50+(walk&&frame===3?2:0),8,4);
    r(black,20,40,24,11);r(shirt,21,41,22,9);r(black,16,41,6,8);r(black,42,41,6,8);r(skin,17,44,4,4);r(skin,43,44,4,4);
    r(blue,23,43,18,8);r(blue,23,40,4,6);r(blue,37,40,4,6);r(black,30,47,4,4);r('#b8b8b8',27,44,10,2);
    r(black,17,21,30,20);r(skin,19,24,26,15);r(black,15,29,4,7);r(black,45,29,4,7);r(skin,16,30,3,5);r(skin,45,30,3,5);
    r(hair,16,17,31,11);r(hair,19,15,8,4);r(hair,18,25,8,4);r(hair,28,24,6,5);r(hair,39,25,7,4);
    if(dir==='up')r(hair,18,25,28,14);else if(dir==='down'){r(black,23,30,3,5);r(black,38,30,3,5);r('#777777',29,37,6,1);}else if(dir==='right')r(black,38,30,3,5);else r(black,23,30,3,5);
    if(pose.type==='plant'||pose.type==='water'||pose.type==='harvest'){var lift=(frame%2)*2;r(black,44,43-lift,8,5);r(skin,45,44-lift,6,3);r(pose.type==='water'?p.waterHi:pose.type==='plant'?p.leafHi:p.accent,51,45-lift,5,4);}
  }
  var sprites={},states={},listeners=[];
  if(typeof Image!=='undefined'){
    [['down','assets/farmer-pixel-front-epaper.png'],['right','assets/farmer-pixel-side-epaper.png'],['up','assets/farmer-pixel-back-epaper.png']].forEach(function(entry){
      var key=entry[0],image=new Image();sprites[key]=image;states[key]='loading';
      image.onload=function(){states[key]='ready';listeners.forEach(function(fn){fn();});};
      image.onerror=function(){states[key]='error';listeners.forEach(function(fn){fn();});};image.src=entry[1];
    });
  }
  function status(){var values=Object.keys(states).map(function(key){return states[key];});return !values.length?'unavailable':values.indexOf('error')>=0?'error':values.every(function(v){return v==='ready';})?'ready':'loading';}
  function onAssetsChanged(fn){listeners.push(fn);if(status()!=='loading')fn();}
  function draw(g,p,pose){
    pose=pose||{};var direction=pose.direction||'down',key=direction==='left'?'right':direction,image=sprites[key];
    if(!image||states[key]!=='ready'){drawFallback(g,p,pose);return;}
    var frame=Math.floor(pose.frame||0),walk=pose.type==='walk',action=pose.type==='plant'||pose.type==='water'||pose.type==='harvest';
    g.save();if(direction==='left'){g.translate(64,0);g.scale(-1,1);}
    // Keep the head and shoe width and height unchanged. Shorten only the
    // torso and leg region, move the head down, and retain the shoe baseline.
    // The source's opaque pixels end at y=334 of 360 in every direction.
    var unit=64/360,stepping=walk&&frame%2,bob=stepping?1:0;
    g.drawImage(image,0,0,360,176,0,50*unit+bob,64,176*unit);
    g.drawImage(image,0,176,360,124,0,226*unit+bob,64,74*unit);
    var left=stepping?(frame===1?1:-1):0,right=-left;
    g.drawImage(image,0,300,180,35,0,300*unit+left,32,35*unit);
    g.drawImage(image,180,300,180,35,32,300*unit+right,32,35*unit);
    if(action){
      var lift=(frame%2)*2;
      function r(col,x,y,w,h){g.fillStyle=col;g.fillRect(x,y-lift,w,h);}
      // A compact visual effect accompanies the action while maintaining the
      // source illustration. Game rules and action targets are unchanged.
      if(pose.type==='plant'){r(p.ink,46,43,5,4);r(p.accentHi,47,44,3,2);r(p.leafHi,52,40,3,2);}
      if(pose.type==='water'){r(p.ink,46,40,9,7);r(p.waterHi,47,41,7,5);r(p.waterHi,55,43,4,2);r(p.white,59,46,2,2);}
      if(pose.type==='harvest'){r(p.leaf,49,39,4,4);r(p.ink,48,42,8,6);r(p.accent,49,43,6,4);}
    }
    g.restore();
  }
  return {draw:draw,status:status,onAssetsChanged:onAssetsChanged};
});

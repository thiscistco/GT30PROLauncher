/* Standalone, original object illustrations used by the farm preview. */
(function(root,factory){if(typeof module==='object'&&module.exports)module.exports=factory();else root.FarmArt=factory();})(typeof globalThis!=='undefined'?globalThis:this,function(){
  'use strict';
  var images={},states={},listeners=[];
  if(typeof Image!=='undefined'){
    [['house','assets/farm-house-epaper.png'],['tree','assets/farm-tree-epaper.png']].forEach(function(item){
      var key=item[0],img=new Image();images[key]=img;states[key]='loading';
      img.onload=function(){states[key]='ready';listeners.forEach(function(fn){fn();});};
      img.onerror=function(){states[key]='error';listeners.forEach(function(fn){fn();});};img.src=item[1];
    });
  }
  function status(){var v=Object.keys(states).map(function(k){return states[k];});return !v.length?'unavailable':v.indexOf('error')>=0?'error':v.every(function(s){return s==='ready';})?'ready':'loading';}
  function draw(g,kind){if(states[kind]!=='ready')return false;g.drawImage(images[kind],0,0,32,32);return true;}
  function onAssetsChanged(fn){listeners.push(fn);if(status()!=='loading')fn();}
  return {draw:draw,status:status,onAssetsChanged:onAssetsChanged};
});

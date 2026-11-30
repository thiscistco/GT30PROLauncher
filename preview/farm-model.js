/* Versioned design model. Simulation is a disposable copy of the design. */
(function(root,factory){if(typeof module==='object'&&module.exports)module.exports=factory();else root.FarmModel=factory();})(typeof globalThis!=='undefined'?globalThis:this,function(){
  'use strict';
  var SIZE=100,MAX_OBJECT_SIZE=10,TYPES=['grass','soil','path','water'],OBJECTS=['tree','house','crop'];
  function copy(x){return JSON.parse(JSON.stringify(x));}
  function integer(n,min,max){return Number.isInteger(n)&&n>=min&&n<=max;}
  function validName(s){return typeof s==='string'&&s.trim().length>0&&s.length<=24;}
  function index(x,y){return y*SIZE+x;}
  function inBounds(x,y){return integer(x,0,SIZE-1)&&integer(y,0,SIZE-1);}
  function dims(o){return {width:o.width||1,height:o.height||1};}
  function defaultDesign(){
    var cells=Array.from({length:SIZE*SIZE},function(){return {ground:'grass',object:null,elevation:0,ramp:false};});
    function cell(x,y){return cells[index(x,y)];}var origin=44;
    for(var y=4;y<=10;y++)cell(origin+5,origin+y).ground='path';
    for(var yy=6;yy<=9;yy++)for(var x=7;x<=9;x++)cell(origin+x,origin+yy).ground='soil';
    [[1,1],[2,3],[10,1],[10,4],[1,9],[11,10]].forEach(function(p){cell(origin+p[0],origin+p[1]).object={type:'tree'};});
    cell(origin+5,origin+3).object={type:'house'};cell(origin+2,origin+6).ground='water';cell(origin+2,origin+7).ground='water';cell(origin+3,origin+6).ground='water';cell(origin+3,origin+7).ground='water';
    return {version:6,tileSize:256,cameraTilt:40,width:SIZE,height:SIZE,cells:cells,player:{x:origin+5,y:origin+8},startingCoins:30,crops:[{id:'turnip',name:'Lobak',growSeconds:20,price:3,reward:8,water:true},{id:'carrot',name:'Wortel',growSeconds:35,price:5,reward:13,water:true},{id:'wheat',name:'Gandum',growSeconds:50,price:6,reward:18,water:false}]};
  }
  // Values are anchor indices; -1 means unoccupied. Validate once while building.
  function occupancy(d,strict){
    var occupied=new Int32Array(SIZE*SIZE);occupied.fill(-1);
    d.cells.forEach(function(cell,i){var o=cell.object;if(!o)return;var x=i%SIZE,y=Math.floor(i/SIZE),sz=dims(o);
      if(!integer(sz.width,1,MAX_OBJECT_SIZE)||!integer(sz.height,1,MAX_OBJECT_SIZE)||x+sz.width>SIZE||y+sz.height>SIZE)throw Error('Ukuran objek di luar batas peta.');
      for(var yy=y;yy<y+sz.height;yy++)for(var xx=x;xx<x+sz.width;xx++){var at=index(xx,yy);if(occupied[at]!==-1)throw Error('Objek tidak boleh bertumpuk.');if(strict&&(d.cells[at].elevation||0)!==(cell.elevation||0))throw Error('Objek harus berada di permukaan rata.');if(strict&&o.type==='crop'&&d.cells[at].ground!=='soil')throw Error('Tanaman harus berada di tanah.');occupied[at]=i;}
    });return occupied;
  }
  function objectAt(d,x,y,occupied){if(!inBounds(x,y))return null;var i=(occupied||occupancy(d,false))[index(x,y)];return i<0?null:{x:i%SIZE,y:Math.floor(i/SIZE),object:d.cells[i].object};}
  function walkable(d,x,y,occupied){if(!inBounds(x,y))return false;var c=d.cells[index(x,y)],o=objectAt(d,x,y,occupied);return c.ground!=='water'&&(!o||(o.object.type!=='house'&&o.object.type!=='tree'));}
  function validate(raw){
    var legacy=raw&&raw.version===1&&raw.width===12&&raw.height===12,side=legacy?12:SIZE;
    if(!raw||(!legacy&&((raw.version!==2&&raw.version!==3&&raw.version!==4&&raw.version!==5&&raw.version!==6)||(raw.version===3&&raw.tileSize!==64)||(raw.version===4&&raw.tileSize!==360)||((raw.version===5||raw.version===6)&&(raw.tileSize!==256||!integer(raw.cameraTilt,0,60)))||raw.width!==SIZE||raw.height!==SIZE))||!Array.isArray(raw.cells)||raw.cells.length!==side*side||!Array.isArray(raw.crops)||raw.crops.length!==3||!integer(raw.startingCoins,0,99999))throw Error('Format atau ukuran peta tidak valid.');
    var ids=new Set(),crops=raw.crops.map(function(c){if(!c||typeof c.id!=='string'||!/^[a-z0-9_-]{1,24}$/.test(c.id)||ids.has(c.id)||!validName(c.name)||!integer(c.growSeconds,1,86400)||!integer(c.price,0,99999)||!integer(c.reward,0,99999)||typeof c.water!=='boolean')throw Error('Aturan tanaman tidak valid.');ids.add(c.id);return {id:c.id,name:c.name.trim(),growSeconds:c.growSeconds,price:c.price,reward:c.reward,water:c.water};});
    var source=raw.cells.map(function(c){if(!c||TYPES.indexOf(c.ground)<0||!(c.object===null||(c.object&&OBJECTS.indexOf(c.object.type)>=0)))throw Error('Petak peta tidak valid.');var o=null;
      if(c.object){o={type:c.object.type};if(o.type==='crop'){if(!ids.has(c.object.cropId)||c.ground!=='soil')throw Error('Tanaman harus di tanah dan memiliki jenis yang valid.');o.cropId=c.object.cropId;}if(raw.version>=5){var w=c.object.width===undefined?1:c.object.width,h=c.object.height===undefined?1:c.object.height;if(!integer(w,1,MAX_OBJECT_SIZE)||!integer(h,1,MAX_OBJECT_SIZE))throw Error('Ukuran objek tidak valid.');if(w!==1||h!==1){o.width=w;o.height=h;}}}var elevation=raw.version===6?c.elevation:0,ramp=raw.version===6?c.ramp:false;if(!integer(elevation,0,5)||typeof ramp!=='boolean')throw Error('Elevasi tidak valid.');return {ground:c.ground,object:o,elevation:elevation,ramp:ramp};});
    if(!raw.player||!integer(raw.player.x,0,side-1)||!integer(raw.player.y,0,side-1))throw Error('Posisi karakter tidak valid.');
    var cells=source,offset=legacy?44:0;if(legacy){cells=Array.from({length:SIZE*SIZE},function(){return {ground:'grass',object:null,elevation:0,ramp:false};});source.forEach(function(c,i){cells[index(i%12+offset,Math.floor(i/12)+offset)]=c;});}
    var d={version:6,tileSize:256,cameraTilt:raw.version>=5?raw.cameraTilt:40,width:SIZE,height:SIZE,cells:cells,player:{x:raw.player.x+offset,y:raw.player.y+offset},startingCoins:raw.startingCoins,crops:crops};
    var occ=occupancy(d,true);if(!walkable(d,d.player.x,d.player.y,occ))throw Error('Karakter tidak boleh berada pada objek atau air.');return d;
  }
  function resize(d,x,y,width,height){
    var occ=occupancy(d,false),found=objectAt(d,x,y,occ);if(!found||!integer(width,1,MAX_OBJECT_SIZE)||!integer(height,1,MAX_OBJECT_SIZE))return false;
    var ax=found.x,ay=found.y,o=found.object;if(ax+width>SIZE||ay+height>SIZE)return false;
    var old=dims(o);if(old.width===width&&old.height===height)return false;
    for(var yy=ay;yy<ay+height;yy++)for(var xx=ax;xx<ax+width;xx++){var pos=index(xx,yy),cell=d.cells[pos];if(occ[pos]!==-1&&occ[pos]!==index(ax,ay))return false;if((cell.elevation||0)!==(d.cells[index(ax,ay)].elevation||0))return false;if(cell.ground==='water'&&(xx>=ax+old.width||yy>=ay+old.height))return false;if(o.type==='crop'&&cell.ground!=='soil')return false;if((o.type==='tree'||o.type==='house')&&d.player.x===xx&&d.player.y===yy)return false;}
    if(width===1&&height===1){delete o.width;delete o.height;}else{o.width=width;o.height=height;}return true;
  }
  function paint(d,x,y,tool,cropId){
    if(!inBounds(x,y))return false;var occ=occupancy(d,false),found=objectAt(d,x,y,occ),c=d.cells[index(x,y)],before=JSON.stringify({cell:c,player:d.player}),atPlayer=d.player.x===x&&d.player.y===y;
    if(tool==='raise'||tool==='lower'){var level=(c.elevation||0)+(tool==='raise'?1:-1);if(level<0||level>5||found)return false;c.elevation=level;return true;}else if(tool==='ramp'){c.ramp=!c.ramp;return true;}
    if(TYPES.indexOf(tool)>=0){if(tool==='water'&&(atPlayer||found))return false;if(found&&found.object.type==='crop'&&tool!=='soil'){var sz=dims(found.object);if(sz.width!==1||sz.height!==1)return false;d.cells[index(found.x,found.y)].object=null;}c.ground=tool;}
    else if(tool==='tree'||tool==='house'||tool==='crop'){
      if((tool==='tree'||tool==='house')&&(atPlayer||c.ground==='water'))return false;if(tool==='crop'&&!d.crops.some(function(crop){return crop.id===cropId;}))return false;
      if(found)return false; // Never overwrite an existing object; erase it explicitly.
      if(tool==='crop'){c.ground='soil';c.object={type:'crop',cropId:cropId};}else c.object={type:tool};
    }else if(tool==='erase'){if(!found)return false;d.cells[index(found.x,found.y)].object=null;return true;}
    else if(tool==='player'){if(!walkable(d,x,y,occ))return false;d.player={x:x,y:y};}
    return before!==JSON.stringify({cell:c,player:d.player});
  }
  function moveObject(d,x,y,tx,ty){var occ=occupancy(d,false),found=objectAt(d,x,y,occ);if(!found||!inBounds(tx,ty))return false;var o=found.object,sz=dims(o),anchor=index(found.x,found.y);if(tx===found.x&&ty===found.y||tx+sz.width>SIZE||ty+sz.height>SIZE)return false;var elevation=d.cells[index(tx,ty)].elevation||0;for(var yy=ty;yy<ty+sz.height;yy++)for(var xx=tx;xx<tx+sz.width;xx++){var i=index(xx,yy),c=d.cells[i];if((occ[i]!==-1&&occ[i]!==anchor)||c.ground==='water'||(c.elevation||0)!==elevation||(o.type==='crop'&&c.ground!=='soil')||((o.type==='tree'||o.type==='house')&&d.player.x===xx&&d.player.y===yy))return false;}d.cells[anchor].object=null;d.cells[index(tx,ty)].object=o;return true;}
  function begin(d,now){var sim=copy(d);sim.coins=sim.startingCoins;sim.cells.forEach(function(c){if(c.object&&c.object.type==='crop'){var crop=sim.crops.find(function(v){return v.id===c.object.cropId;});c.object.watered=!crop.water;c.object.startedAt=crop.water?null:now;}});return sim;}
  function findPath(d,tx,ty){
    var occ=occupancy(d,false);if(!walkable(d,tx,ty,occ))return null;
    var start=index(d.player.x,d.player.y),target=index(tx,ty),previous=new Int32Array(SIZE*SIZE),queue=new Int32Array(SIZE*SIZE),head=0,tail=0;previous.fill(-1);previous[start]=start;queue[tail++]=start;
    while(head<tail&&previous[target]===-1){var current=queue[head++],x=current%SIZE,y=Math.floor(current/SIZE);[[1,0],[-1,0],[0,1],[0,-1]].forEach(function(dir){var nx=x+dir[0],ny=y+dir[1];if(!walkable(d,nx,ny,occ))return;var from=d.cells[current],to=d.cells[index(nx,ny)],delta=Math.abs((from.elevation||0)-(to.elevation||0));if(delta>1||(delta===1&&!from.ramp&&!to.ramp))return;var ni=index(nx,ny);if(previous[ni]!==-1)return;previous[ni]=current;queue[tail++]=ni;});}
    if(previous[target]===-1)return null;var route=[],at=target;while(at!==start){route.push({x:at%SIZE,y:Math.floor(at/SIZE)});at=previous[at];}route.push({x:d.player.x,y:d.player.y});return route.reverse();
  }
  function interact(sim,x,y,action,cropId,now){
    if(!inBounds(x,y))return 'Petak tidak tersedia.';var cell=sim.cells[index(x,y)],found=objectAt(sim,x,y),o=found&&found.object;
    if(action==='move'){if(!findPath(sim,x,y))return 'Jalan ke sana terhalang.';sim.player={x:x,y:y};return 'Karakter berpindah.';}
    if(cell.ground!=='soil')return 'Pilih petak tanah untuk berkebun.';
    if(action==='plant'){if(o)return 'Petak ini sudah terisi.';var crop=sim.crops.find(function(v){return v.id===cropId;});if(!crop)return 'Pilih jenis benih.';if(sim.coins<crop.price)return 'Koin tidak cukup untuk membeli benih.';sim.coins-=crop.price;cell.object={type:'crop',cropId:crop.id,watered:!crop.water,startedAt:crop.water?null:now};return crop.water?'Benih ditanam. Siram agar tumbuh.':'Benih ditanam dan mulai tumbuh.';}
    if(!o||o.type!=='crop')return 'Tidak ada tanaman di petak ini.';var cfg=sim.crops.find(function(v){return v.id===o.cropId;});
    if(action==='water'){if(o.watered)return 'Tanaman ini sudah disiram atau tidak memerlukan air.';o.watered=true;o.startedAt=now;return 'Tanaman disiram dan mulai tumbuh.';}
    if(action==='harvest'){if(o.startedAt===null)return 'Siram tanaman agar mulai tumbuh.';if(now-o.startedAt<cfg.growSeconds*1000)return 'Tanaman belum siap dipanen.';sim.coins+=cfg.reward;sim.cells[index(found.x,found.y)].object=null;return 'Panen berhasil: +'+cfg.reward+' koin.';}
    return 'Pilih aksi permainan.';
  }
  return {SIZE:SIZE,MAX_OBJECT_SIZE:MAX_OBJECT_SIZE,defaultDesign:defaultDesign,validate:validate,paint:paint,resize:resize,moveObject:moveObject,dims:dims,occupancy:occupancy,objectAt:objectAt,begin:begin,interact:interact,walkable:walkable,findPath:findPath,copy:copy};
});

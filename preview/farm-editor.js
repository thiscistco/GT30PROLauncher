/* Preview-only farming editor and disposable playtest; no launcher files are changed. */
(function(){
  'use strict';
  var M=window.FarmModel, Camera=window.FarmCamera, Character=window.FarmCharacter, Art=window.FarmArt, root=document.getElementById('farmEditor'); if(!M||!Camera||!Character||!Art||!root)return;
  var byId=function(id){return document.getElementById(id);}, canvas=byId('farmCanvas'), ctx=canvas.getContext('2d');
  if(!ctx || typeof ctx.fillRect!=='function') { byId('tabFarmEditor').disabled=true; byId('tabFarmEditor').title='Canvas tidak tersedia'; return; }
  var design=M.defaultDesign(), simulation=null, mode='edit', selectedPanel='objects', tool='grass', playTool='move', cursor={x:49,y:52}, history=[], future=[], stroke=null, lastCell='', camera={x:0,y:0,zoom:0.5,tilt:40}, panning=false, panLast=null, miniDirty=true, selectedObject=null, objectHits=[], tiltBefore=null;
  var animation=null, animationFrame=0, facing='down', dragObject=null, pointers=new Map(), gesture=null, groundHits=[];
  var minimap=byId('farmMinimap'),miniCtx=minimap.getContext('2d'),miniBase=document.createElement('canvas');miniBase.width=100;miniBase.height=100;var miniBaseCtx=miniBase.getContext('2d');
  var cropEditing=design.crops[0].id, dirty=false, theme=root.dataset.theme==='dark'?'dark':'light', storageKey='gt30_farm_design_v1';
  try {var saved=localStorage.getItem(storageKey);if(saved){var raw=JSON.parse(saved);design=M.validate(raw);if(raw.version!==7){try{localStorage.setItem(storageKey,JSON.stringify(design));}catch(e){dirty=true;status('Objek lama telah dihapus dari tampilan, tetapi penyimpanan gagal. Simpan lagi atau ekspor JSON.');}}}} catch(e) { status('Rancangan tersimpan tidak dapat dibaca; data lama tidak diubah.'); }
  camera.tilt=design.cameraTilt;cursor={x:design.player.x,y:design.player.y};Camera.center(camera,cursor.x,cursor.y);byId('farmTilt').value=design.cameraTilt;byId('farmTiltValue').textContent=design.cameraTilt+'°';
  var tools=[['grass','Rumput'],['stone','Batu'],['soil','Tanah'],['sand','Pasir'],['path','Jalan'],['water','Air'],['player','Karakter']];
  var actions=[['move','↗','Berjalan']];
  function status(message){byId('farmStatus').textContent=message;}
  function snapshot(){return JSON.stringify(design);}
  function pushUndo(before){if(before===snapshot())return;history.push(before);if(history.length>30)history.shift();future=[];dirty=true;refreshHistory();updateSaveHint();}
  function refreshHistory(){byId('farmUndo').disabled=!history.length;byId('farmRedo').disabled=!future.length;}
  function updateSaveHint(){var where=window.FarmAndroid?'perangkat':'browser';byId('farmSaveHint').textContent=dirty?'Ada perubahan yang belum disimpan di '+where+'.':'Simpan di '+where+' atau ekspor berkas untuk melanjutkan nanti.';}
  function save(){try{localStorage.setItem(storageKey,snapshot());dirty=false;updateSaveHint();status(window.FarmAndroid?'Rancangan disimpan di perangkat ini.':'Rancangan disimpan di browser ini.');}catch(e){status('Tidak dapat menyimpan rancangan. Ekspor JSON sebagai cadangan.');}}
  function refreshSelects(){
    ['farmPaintCrop','farmCropSelect','farmPlayCrop'].forEach(function(id){var select=byId(id),selected=select.value;select.textContent='';design.crops.forEach(function(c){var option=document.createElement('option');option.value=c.id;option.textContent=c.name;select.appendChild(option);});if(design.crops.some(function(c){return c.id===selected;}))select.value=selected;});
    if(!design.crops.some(function(c){return c.id===cropEditing;}))cropEditing=design.crops[0].id;byId('farmCropSelect').value=cropEditing;
  }
  function loadCrop(){var c=design.crops.find(function(item){return item.id===cropEditing;});byId('farmCropName').value=c.name;byId('farmCropTime').value=c.growSeconds;byId('farmCropCost').value=c.price;byId('farmCropReward').value=c.reward;byId('farmCropWater').checked=c.water;byId('farmStartingCoins').value=design.startingCoins;}
  function applyCrop(){
    var c=design.crops.find(function(item){return item.id===cropEditing;}), name=byId('farmCropName').value.trim(), grow=Number(byId('farmCropTime').value), cost=Number(byId('farmCropCost').value), reward=Number(byId('farmCropReward').value), coins=Number(byId('farmStartingCoins').value);
    if(!name||name.length>24 || !byId('farmCropTime').value || !byId('farmCropCost').value || !byId('farmCropReward').value || !byId('farmStartingCoins').value || !Number.isInteger(coins)||coins<0||coins>99999 || !Number.isInteger(grow)||grow<1||grow>86400||!Number.isInteger(cost)||cost<0||cost>99999||!Number.isInteger(reward)||reward<0||reward>99999){status('Periksa nama dan angka: waktu 1–86400 detik, koin 0–99999.');return false;}
    var before=snapshot();c.name=name;c.growSeconds=grow;c.price=cost;c.reward=reward;c.water=byId('farmCropWater').checked;design.startingCoins=coins;pushUndo(before);refreshSelects();loadCrop();return true;
  }
  byId('farmCropSelect').addEventListener('change',function(){var next=this.value;if(!applyCrop()){this.value=cropEditing;return;}cropEditing=next;loadCrop();});
  byId('farmApplyCrop').addEventListener('click',function(){if(applyCrop())status(window.FarmAndroid?'Aturan tanaman diperbarui. Simpan rancangan di perangkat.':'Aturan tanaman diperbarui. Simpan rancangan agar tetap ada di browser.');});
  function undo(redo){if(!applyCrop())return;var from=redo?future:history,to=redo?history:future;if(!from.length)return;to.push(snapshot());design=M.validate(JSON.parse(from.pop()));selectedObject=null;Camera.tilt(camera,design.cameraTilt);byId('farmTilt').value=design.cameraTilt;byId('farmTiltValue').textContent=design.cameraTilt+'°';miniDirty=true;dirty=true;refreshSelects();loadCrop();refreshHistory();updateSaveHint();render();status(redo?'Perubahan dikembalikan.':'Perubahan diurungkan.');}
  byId('farmUndo').addEventListener('click',function(){undo(false);});byId('farmRedo').addEventListener('click',function(){undo(true);});byId('farmSave').addEventListener('click',function(){if(applyCrop())save();});
  byId('farmExport').addEventListener('click',function(){if(!applyCrop())return;var nativeBridge=window.FarmAndroid,json=JSON.stringify(design);if(nativeBridge&&typeof nativeBridge.beginExport==='function'){try{if(!nativeBridge.beginExport(json.length)){status('Ekspor lain sedang berlangsung atau rancangan terlalu besar.');return;}for(var i=0;i<json.length;i+=16384)if(!nativeBridge.appendExport(json.slice(i,i+16384)))throw Error('Gagal mengirim data.');if(!nativeBridge.finishExport())throw Error('Gagal menyiapkan ekspor.');status('Pilih lokasi untuk menyimpan JSON.');}catch(e){nativeBridge.cancelExport();status('Ekspor gagal.');}return;}var blob=new Blob([JSON.stringify(design,null,2)],{type:'application/json'}),url=URL.createObjectURL(blob),a=document.createElement('a');a.href=url;a.download='gt30-kebun.json';a.click();setTimeout(function(){URL.revokeObjectURL(url);},1000);status('Rancangan diekspor sebagai JSON.');});
  window.farmExportComplete=function(ok){status(ok?'Rancangan diekspor sebagai JSON.':'Ekspor dibatalkan atau gagal.');};
  window.farmHasUnsavedChanges=function(){var c=design.crops.find(function(item){return item.id===cropEditing;});return dirty||!c||byId('farmCropName').value.trim()!==c.name||byId('farmCropTime').value!==String(c.growSeconds)||byId('farmCropCost').value!==String(c.price)||byId('farmCropReward').value!==String(c.reward)||byId('farmCropWater').checked!==c.water||byId('farmStartingCoins').value!==String(design.startingCoins);};
  byId('farmImport').addEventListener('click',function(){byId('farmImportFile').click();});
  byId('farmImportFile').addEventListener('change',function(){var f=this.files[0];this.value='';if(!f)return;if(f.size>2*1024*1024){status('Berkas terlalu besar (maksimum 2 MB).');return;}
    var read=typeof f.text==='function'?f.text():new Promise(function(resolve,reject){var reader=new FileReader();reader.onload=function(){resolve(reader.result);};reader.onerror=function(){reject(reader.error);};reader.readAsText(f);});
    read.then(function(text){if(typeof text!=='string'||text.length>2*1024*1024)throw Error('Berkas terlalu besar.');var next=M.validate(JSON.parse(text));if(!applyCrop())return;if(dirty&&!window.confirm('Ganti rancangan yang belum disimpan?'))return;var before=snapshot();design=next;miniDirty=true;pushUndo(before);cropEditing=design.crops[0].id;setMode('edit',true);refreshSelects();loadCrop();render();status(window.FarmAndroid?'Rancangan diimpor. Simpan di perangkat jika ingin menyimpannya.':'Rancangan diimpor. Simpan di browser jika ingin menyimpannya.');}).catch(function(){status('Impor gagal: berkas JSON atau rancangan tidak valid.');});
  });
  // Muted, limited e-paper-inspired colors for the palette and 2D fallback.
  var C={light:{grass:'#a9b47a',grassHi:'#d0d6a8',grassLow:'#78895e',soil:'#b68c77',furrow:'#947063',stone:'#9ea59c',stoneHi:'#c6c9b7',stoneLow:'#7c857d',sand:'#d4c49b',sandHi:'#e7d9b4',sandLow:'#b9a47f',path:'#d4c8aa',pathLow:'#ac9e84',water:'#87a5a3',waterHi:'#c4d3c4',trunk:'#806659',leaf:'#6e895f',leafHi:'#a9bc8d',house:'#d9c7a1',roof:'#a97970',roofHi:'#c39480',ink:'#343d35',accent:'#976a5f',accentHi:'#e1d5bb',white:'#f5edda'}};C.dark=C.light;
  function rect(g,col,x,y,w,h){g.fillStyle=col;g.fillRect(x,y,w,h);}
  function hash(x,y,k){var h=Math.imul(x+7,73856093)^Math.imul(y+11,19349663)^Math.imul(k+1,83492791);h^=h>>>13;return (h>>>0)%997;}
  function drawGround(g,type,x,y,p,neighbors){
    var base=type==='stone'?p.stone:type==='soil'?p.soil:type==='sand'?p.sand:type==='path'?p.path:type==='water'?p.water:p.grass;rect(g,base,0,0,32,32);
    if(type==='grass'){
      // Tiny, sparse pixel tufts, not a visible checkerboard.
      for(var i=0;i<3;i++){var px=3+hash(x,y,i*5)%24,py=3+hash(y,x,i*5+2)%24;rect(g,p.grassLow,px,py,1,3);rect(g,p.grassLow,px+2,py-1,1,3);rect(g,p.grassHi,px+1,py+1,1,1);}
    }else if(type==='stone'){
      for(var st=0;st<5;st++){var sx=3+hash(x,y,st*3+17)%25,sy=3+hash(y,x,st*3+19)%25;rect(g,p.stoneLow,sx,sy,3,2);rect(g,p.stoneHi,sx+1,sy-1,3,1);}
    }else if(type==='sand'){
      for(var si=0;si<5;si++){var ax=2+hash(x,y,si*3+41)%27,ay=2+hash(y,x,si*3+43)%27;rect(g,p.sandLow,ax,ay,2,1);rect(g,p.sandHi,ax+2,ay+2,2,1);}
    }else if(type==='soil'){
      // Plain earth rather than planted furrows; plants are currently unavailable.
      for(var so=0;so<5;so++){var dx=3+hash(x,y,so*5+73)%25,dy=3+hash(y,x,so*5+75)%25;rect(g,p.furrow,dx,dy,2,1);rect(g,p.accentHi,dx+1,dy+2,2,1);}
    }else if(type==='path'){
      rect(g,p.pathLow,0,0,32,1);rect(g,p.pathLow,0,31,32,1);rect(g,p.white,4,6,3,1);rect(g,p.pathLow,21,21,3,1);rect(g,p.white,13,25,2,1);
    }else if(type==='water'){
      rect(g,p.waterHi,3,7,9,1);rect(g,p.waterHi,18,19,9,1);rect(g,p.waterHi,6,24,5,1);
    }
  }
  function drawObject(g,obj,p,stage){
    if(!obj)return;
    if(obj.type==='tree'||obj.type==='house'){
      if(Art.draw(g,obj.type))return;
      // Visible fallback while assets load or if an image is unavailable.
      if(obj.type==='tree'){rect(g,p.trunk,13,20,6,10);rect(g,p.ink,5,7,22,16);rect(g,p.leaf,7,5,18,17);rect(g,p.leafHi,10,7,10,3);}
      else {rect(g,p.ink,3,12,26,17);rect(g,p.house,5,13,22,14);rect(g,p.roof,3,6,26,8);rect(g,p.roofHi,7,5,18,3);rect(g,p.trunk,13,18,6,10);}
    }else if(obj.type==='crop'){
      rect(g,p.ink,15,14,2,10);rect(g,p.leaf,12,15,4,5);rect(g,p.leafHi,17,12,4,6);
      if(stage>=1){rect(g,p.ink,10,11,4,5);rect(g,p.leafHi,11,10,4,5);rect(g,p.leaf,18,9,4,6);rect(g,p.leafHi,19,8,3,5);}
      if(stage>=2){rect(g,p.ink,13,18,7,5);rect(g,p.accent,14,18,5,4);rect(g,p.accentHi,15,18,3,1);}
    }
  }
  function neighborsFor(d,x,y,type){function same(a,b){return a>=0&&b>=0&&a<M.SIZE&&b<M.SIZE&&d.cells[b*M.SIZE+a].ground===type&&(d.cells[b*M.SIZE+a].elevation||0)===(d.cells[y*M.SIZE+x].elevation||0);}return {up:same(x,y-1),down:same(x,y+1),left:same(x-1,y),right:same(x+1,y)};}
  function stageFor(c,d,now){if(!c.object||c.object.type!=='crop')return 0;if(mode==='edit')return 2;var crop=d.crops.find(function(v){return v.id===c.object.cropId;});if(c.object.startedAt===null)return 0;var progress=Math.max(0,now-c.object.startedAt)/(crop.growSeconds*1000);return progress>=1?2:progress>=.5?1:0;}
  function renderMini(d,p){
    if(miniDirty){var occ=M.occupancy(d,false);d.cells.forEach(function(cell,i){var color=cell.ground==='stone'?p.stone:cell.ground==='soil'?p.soil:cell.ground==='sand'?p.sand:cell.ground==='path'?p.path:cell.ground==='water'?p.water:p.grass;var anchor=occ[i],object=anchor<0?null:d.cells[anchor].object;if(object)color=object.type==='crop'?p.accent:p.ink;rect(miniBaseCtx,color,i%M.SIZE,Math.floor(i/M.SIZE),1,1);});miniDirty=false;}
    miniCtx.clearRect(0,0,100,100);miniCtx.drawImage(miniBase,0,0);miniCtx.fillStyle=p.accent;miniCtx.fillRect(d.player.x,d.player.y,1,1);
    var v=Camera.visible(camera);miniCtx.strokeStyle=p.accent;miniCtx.lineWidth=1;miniCtx.strokeRect(v.left+.5,v.top+.5,Math.max(0,v.right-v.left-1),Math.max(0,v.bottom-v.top-1));
  }
  function updateObjectControls(){
    var found=selectedObject&&M.objectAt(design,selectedObject.x,selectedObject.y),sz=found&&M.dims(found.object);
    if(!found){selectedObject=null;byId('farmObjectSize').textContent='—';}else byId('farmObjectSize').textContent=sz.width+'×'+sz.height;
    byId('farmWidthOut').disabled=!sz||sz.width===1;byId('farmHeightOut').disabled=!sz||sz.height===1;byId('farmWidthIn').disabled=!sz||sz.width>=M.MAX_OBJECT_SIZE;byId('farmHeightIn').disabled=!sz||sz.height>=M.MAX_OBJECT_SIZE;
    byId('farmSelect').setAttribute('aria-pressed',String(!panning&&tool==='select'));byId('farmErase').setAttribute('aria-pressed',String(!panning&&tool==='erase'));byId('farmPan').setAttribute('aria-pressed',String(panning));
  }
  function render(){
    var d=simulation||design,p=C[theme],now=Date.now(),v=Camera.visible(camera),z=camera.zoom,factor=Camera.factor(camera);
    var position=animation&&animation.type==='walk'?animation.position:d.player,step=Camera.heightOffset(camera,1),tw=Camera.TILE*z,th=tw*factor;
    ctx.setTransform(1,0,0,1,0,0);ctx.imageSmoothingEnabled=false;ctx.clearRect(0,0,Camera.WIDTH,Camera.HEIGHT);rect(ctx,p.grassLow,0,0,Camera.WIDTH,Camera.HEIGHT);
    // Raised surfaces, their front faces, and upright sprites are painted in
    // world-depth order. Picking uses the same projected surface rectangles.
    var sprites=[],byRow={},chosen=mode==='edit'&&selectedObject&&M.objectAt(design,selectedObject.x,selectedObject.y);groundHits=[];objectHits=[];
    d.cells.forEach(function(cell,i){if(!cell.object)return;var x=i%M.SIZE,y=Math.floor(i/M.SIZE),sz=M.dims(cell.object),bottom=Camera.project(camera,x*Camera.TILE,(y+sz.height)*Camera.TILE,cell.elevation||0),w=sz.width*tw,h=sz.height*tw,left=bottom.x,top=bottom.y-h;
      if(left+w<0||left>Camera.WIDTH||top+h<0||top>Camera.HEIGHT)return;var item={type:'object',x:x,y:y,cell:cell,sz:sz,left:left,top:top,w:w,h:h,depth:y+sz.height};sprites.push(item);
    });
    function elevationAt(x,y){x=Math.max(0,Math.min(M.SIZE-1,x));y=Math.max(0,Math.min(M.SIZE-1,y));return d.cells[y*M.SIZE+x].elevation||0;}
    var px0=Math.floor(position.x),py0=Math.floor(position.y),fx=position.x-px0,fy=position.y-py0,hi0=elevationAt(px0,py0)*(1-fx)+elevationAt(px0+1,py0)*fx,hi1=elevationAt(px0,py0+1)*(1-fx)+elevationAt(px0+1,py0+1)*fx;
    var cp=Camera.project(camera,(position.x+.5)*Camera.TILE,(position.y+.5)*Camera.TILE,hi0*(1-fy)+hi1*fy);sprites.push({type:'player',x:cp.x,y:cp.y,depth:position.y+.5});
    sprites.sort(function(a,b){return a.depth-b.depth;});sprites.forEach(function(item){var row=Math.max(0,Math.min(M.SIZE-1,Math.ceil(item.depth)-1));(byRow[row]||(byRow[row]=[])).push(item);});
    var start=Math.max(0,v.top-11),end=Math.min(M.SIZE,v.bottom+6);
    for(var y=start;y<end;y++){
      for(var x=v.left;x<v.right;x++){
        var cell=d.cells[y*M.SIZE+x],level=cell.elevation||0,pt=Camera.project(camera,x*Camera.TILE,y*Camera.TILE,level),front=y+1<M.SIZE?(d.cells[(y+1)*M.SIZE+x].elevation||0):0,face=Math.max(0,level-front)*step;
        if(pt.y+th+face<0||pt.y>Camera.HEIGHT)continue;
        ctx.save();ctx.translate(pt.x,pt.y);ctx.scale(tw/32,th/32);drawGround(ctx,cell.ground,x,y,p,neighborsFor(d,x,y,cell.ground));ctx.restore();
        if(mode==='edit'){ctx.strokeStyle='rgba(52,61,53,.16)';ctx.lineWidth=Math.max(1,z);ctx.strokeRect(pt.x,pt.y,tw,th);}
        groundHits.push({x:x,y:y,left:pt.x,top:pt.y,w:tw,h:th});
        if(face>0){rect(ctx,p.trunk,pt.x,pt.y+th,tw,face);rect(ctx,p.pathLow,pt.x,pt.y+th,tw,Math.min(face,Math.max(1,z*4)));groundHits.push({x:x,y:y,left:pt.x,top:pt.y+th,w:tw,h:face});}
        // A stair marker appears on the lower cell, aimed toward each higher
        // neighbor that is connected by the same rule used by pathfinding.
        [[0,-1],[0,1],[-1,0],[1,0]].forEach(function(dir){var nx=x+dir[0],ny=y+dir[1];if(nx<0||ny<0||nx>=M.SIZE||ny>=M.SIZE)return;var n=d.cells[ny*M.SIZE+nx];if((n.elevation||0)!==level+1||(!cell.ramp&&!n.ramp))return;ctx.strokeStyle=p.accentHi;ctx.lineWidth=Math.max(1,z*7);for(var k=0;k<4;k++){ctx.beginPath();if(dir[1]){var sy=pt.y+th*(.2+k*.2);ctx.moveTo(pt.x+tw*.27,sy);ctx.lineTo(pt.x+tw*.73,sy);}else{var sx=pt.x+tw*(.2+k*.2);ctx.moveTo(sx,pt.y+th*.27);ctx.lineTo(sx,pt.y+th*.73);}ctx.stroke();}});
        if(cell.ramp){ctx.strokeStyle=p.accentHi;ctx.lineWidth=Math.max(1,z*3);ctx.strokeRect(pt.x+tw*.37,pt.y+th*.37,tw*.26,th*.26);}
        if(chosen&&x===chosen.x&&y===chosen.y){var cs=M.dims(chosen.object);ctx.strokeStyle=p.ink;ctx.lineWidth=Math.max(2,3*z);ctx.strokeRect(pt.x+2,pt.y+2,cs.width*tw-4,cs.height*th-4);}
        if(document.activeElement===canvas&&cursor.x===x&&cursor.y===y){ctx.strokeStyle=p.ink;ctx.lineWidth=Math.max(1,2*z);ctx.strokeRect(pt.x+1,pt.y+1,tw-2,th-2);}
      }
      (byRow[y]||[]).forEach(function(item){ctx.save();if(item.type==='player'){ctx.translate(item.x-179.5*z,item.y-219*z);ctx.scale(z*360/64,z*360/64);Character.draw(ctx,p,{direction:facing,type:animation?animation.type:'idle',frame:animation?animation.frame:0});}else{ctx.translate(item.left,item.top);ctx.scale(item.w/32,item.h/32);drawObject(ctx,item.cell.object,p,stageFor(item.cell,d,now));objectHits.push(item);}ctx.restore();});
    }
    renderMini(d,p);
    canvas.dataset.renderer='2.5d';canvas.dataset.cameraX=String(camera.x);canvas.dataset.cameraY=String(camera.y);canvas.dataset.zoom=String(z);canvas.dataset.cameraFactor=String(factor);canvas.dataset.tilt=String(camera.tilt);canvas.dataset.pose=animation?animation.type:'idle';canvas.dataset.direction=facing;canvas.dataset.playerX=String(d.player.x);canvas.dataset.playerY=String(d.player.y);canvas.dataset.visualX=String(position.x);canvas.dataset.visualY=String(position.y);canvas.dataset.frame=String(animation?animation.frame:0);canvas.dataset.spriteStatus=Character.status();canvas.dataset.artStatus=Art.status();
    byId('farmZoomValue').textContent=z+'×';byId('farmZoomOut').disabled=mode==='play'||z===Camera.ZOOMS[0];byId('farmZoomIn').disabled=mode==='play'||z===Camera.ZOOMS[Camera.ZOOMS.length-1];
    byId('farmViewportNote').textContent=(mode==='play'?'Uji ':'Editor ')+z+'× · petak 256 × 256 px · kamera '+camera.tilt+'° · '+'2.5D'+' · area simulasi 1.224 × 2.720 px';
    byId('farmCoordinates').textContent='PETAK '+(cursor.x+1)+', '+(cursor.y+1);if(simulation)byId('farmCoins').textContent=simulation.coins;updateObjectControls();
  }
  function drawIcon(target,kind){var g=target.getContext('2d'),p=C[theme];g.clearRect(0,0,64,64);g.save();g.scale(2,2);drawGround(g,['grass','stone','soil','sand','path','water'].indexOf(kind)>=0?kind:'grass',1,1,p);if(kind==='erase'){rect(g,p.white,8,10,16,12);rect(g,p.accent,10,12,12,8);}else if(['tree','house','crop'].indexOf(kind)>=0)drawObject(g,{type:kind},p,2);g.restore();if(kind==='player')Character.draw(g,p,{direction:'down'});}
  function makePalette(){var box=byId('farmPalette');box.textContent='';tools.forEach(function(item){var b=document.createElement('button'),icon=document.createElement('canvas'),label=document.createElement('span');b.type='button';b.className='farm-tool';b.dataset.tool=item[0];b.title=item[1];b.setAttribute('aria-pressed',String(tool===item[0]));icon.width=64;icon.height=64;icon.setAttribute('aria-hidden','true');label.textContent=item[1];b.append(icon,label);b.addEventListener('click',function(){tool=item[0];panning=false;selectedObject=null;canvas.style.cursor='crosshair';box.querySelectorAll('button').forEach(function(e){e.setAttribute('aria-pressed',String(e===b));});byId('farmMapHint').textContent='ALAT: '+item[1].toUpperCase();status('');render();});box.appendChild(b);drawIcon(icon,item[0]);});}
  function makeActions(){var box=byId('farmPlayTools');box.textContent='';actions.forEach(function(item){var b=document.createElement('button');b.type='button';b.className='farm-tool';b.dataset.action=item[0];b.textContent=item[1]+'   '+item[2];b.setAttribute('aria-pressed',String(playTool===item[0]));b.addEventListener('click',function(){playTool=item[0];box.querySelectorAll('button').forEach(function(e){e.setAttribute('aria-pressed',String(e===b));});byId('farmMapHint').textContent='AKSI: '+item[2].toUpperCase();status('');});box.appendChild(b);});}
  function updateSideTabs(){
    var objects=selectedPanel==='objects',rules=selectedPanel==='rules';byId('farmEditorTools').hidden=!objects;byId('farmEditorSettings').hidden=!rules;
    [['farmObjectsTab',objects],['farmRulesTab',rules]].forEach(function(pair){var b=byId(pair[0]);b.classList.toggle('active',pair[1]);b.setAttribute('aria-selected',String(pair[1]));b.setAttribute('aria-expanded',String(pair[1]));});
  }
  byId('farmObjectsTab').addEventListener('click',function(){selectedPanel=selectedPanel==='objects'?null:'objects';updateSideTabs();});
  byId('farmRulesTab').addEventListener('click',function(){selectedPanel=selectedPanel==='rules'?null:'rules';updateSideTabs();});
  ['farmObjectsTab','farmRulesTab'].forEach(function(id){byId(id).addEventListener('keydown',function(e){if(['ArrowLeft','ArrowRight','Home','End'].indexOf(e.key)<0)return;e.preventDefault();var next=e.key==='Home'?'farmObjectsTab':e.key==='End'?'farmRulesTab':id==='farmObjectsTab'?'farmRulesTab':'farmObjectsTab';selectedPanel=next==='farmObjectsTab'?'objects':'rules';updateSideTabs();byId(next).focus();});});
  function setMode(next,skipApply){
    if(next==='play' && !skipApply && !applyCrop())return false;
    cancelAnimation();facing='down';mode=next;root.dataset.mode=next;if(tool==='moveObject')tool='select';simulation=next==='play'?M.begin(design,Date.now()):null;playTool='move';miniDirty=true;panning=false;selectedObject=null;byId('farmPan').setAttribute('aria-pressed','false');canvas.style.cursor='crosshair';camera.zoom=0.5;camera.tilt=design.cameraTilt;byId('farmTilt').value=design.cameraTilt;byId('farmTiltValue').textContent=design.cameraTilt+'°';byId('farmToolbar').hidden=next!=='edit';byId('farmTiltControls').hidden=next!=='edit';byId('farmElevationControls').hidden=next!=='edit';var target=(simulation||design).player;cursor={x:target.x,y:target.y};Camera.center(camera,target.x,target.y);
    byId('farmEditorSidebar').hidden=next!=='edit';byId('farmPlayPanel').hidden=next!=='play';updateSideTabs();
    ['farmEditMode','farmPlayMode'].forEach(function(id){var active=(id==='farmEditMode')===(next==='edit');byId(id).classList.toggle('active',active);byId(id).setAttribute('aria-pressed',String(active));});
    byId('farmMapHint').textContent=next==='play'?'AKSI: BERJALAN':'ALAT: '+(tools.find(function(t){return t[0]===tool;})||tools[0])[1].toUpperCase();
    makeActions();render();status(next==='play'?'Simulasi dimulai. Rancangan asli tetap aman.':'Mode desain. Perubahan simulasi tidak disimpan.');return true;
  }
  byId('farmEditMode').addEventListener('click',function(){if(mode!=='edit')setMode('edit');});byId('farmPlayMode').addEventListener('click',function(){if(mode!=='play')setMode('play');});byId('farmRestart').addEventListener('click',function(){setMode('play');});
  function cancelAnimation(){if(animationFrame)cancelAnimationFrame(animationFrame);animationFrame=0;animation=null;}
  function direction(from,to){var dx=to.x-from.x,dy=to.y-from.y;if(!dx&&!dy)return facing;return Math.abs(dx)>Math.abs(dy)?(dx>0?'right':'left'):(dy>0?'down':'up');}
  function animate(){
    if(animationFrame)cancelAnimationFrame(animationFrame);
    animationFrame=requestAnimationFrame(function tick(now){
      animationFrame=0;if(!animation||mode!=='play'||root.hidden)return;
      var elapsed=Math.max(0,now-animation.started);
      if(animation.type==='walk'){
        var route=animation.route,progress=elapsed/180,step=Math.min(Math.floor(progress),route.length-1);
        simulation.player={x:route[step].x,y:route[step].y};
        if(step>=route.length-1){animation=null;Camera.center(camera,simulation.player.x,simulation.player.y);status('Karakter berpindah.');render();return;}
        var from=route[step],to=route[step+1],t=progress-step;facing=direction(from,to);
        animation.position={x:from.x+(to.x-from.x)*t,y:from.y+(to.y-from.y)*t};animation.frame=Math.floor(elapsed/90)%4;
        Camera.center(camera,animation.position.x,animation.position.y);
      }else{
        if(elapsed>=500){animation=null;render();return;}
        animation.frame=Math.floor(elapsed/125)%2;
      }
      render();animationFrame=requestAnimationFrame(tick);
    });
  }
  function act(x,y){
    cursor={x:x,y:y};
    if(mode==='edit'){
      if(tool==='select'){var found=M.objectAt(design,x,y);selectedObject=found?{x:found.x,y:found.y}:null;status(found?'Objek dipilih. Atur lebar dan tinggi pada toolbar.':'Tidak ada objek pada petak ini.');}else if(!M.paint(design,x,y,tool,byId('farmPaintCrop').value))status('Petak tidak berubah. Periksa penempatan alat.');else {selectedObject=null;miniDirty=true;var changed=design.cells[y*M.SIZE+x];status(tool==='raise'||tool==='lower'?'Ketinggian petak: '+changed.elevation+'/5 (128 px per tingkat).':tool==='ramp'?(changed.ramp?'Tangga ditambahkan.':'Tangga dihapus.'):'');}
    }else if(playTool==='move'){
      // A new command starts at the last completed tile; never teleport through obstacles.
      cancelAnimation();var route=M.findPath(simulation,x,y);
      if(!route){status('Jalan ke sana terhalang.');}
      else if(route.length===1){Camera.center(camera,x,y);status('Karakter berpindah.');}
      else {facing=direction(route[0],route[1]);animation={type:'walk',route:route,started:performance.now(),position:{x:route[0].x,y:route[0].y},frame:0};status('Karakter berjalan…');animate();}
    }else{
      cancelAnimation();var result=M.interact(simulation,x,y,playTool,byId('farmPlayCrop').value,Date.now());status(result);
      if(/^Benih ditanam|^Tanaman disiram|^Panen berhasil/.test(result)){facing=direction(simulation.player,{x:x,y:y});animation={type:playTool,started:performance.now(),frame:0};animate();}
      miniDirty=true;
    }
    render();
  }
  function point(event){var box=canvas.getBoundingClientRect(),sx=(event.clientX-box.left)/box.width*Camera.WIDTH,sy=(event.clientY-box.top)/box.height*Camera.HEIGHT;for(var i=groundHits.length-1;i>=0;i--){var hit=groundHits[i];if(sx>=hit.left&&sx<hit.left+hit.w&&sy>=hit.top&&sy<hit.top+hit.h)return {x:hit.x,y:hit.y};}return Camera.cell(camera,sx,sy);}
  function within(p){return p.x>=0&&p.x<M.SIZE&&p.y>=0&&p.y<M.SIZE;}
  function setTool(next){tool=next;panning=false;selectedObject=null;canvas.style.cursor='crosshair';byId('farmPalette').querySelectorAll('button').forEach(function(b){b.setAttribute('aria-pressed',String(b.dataset.tool===next));});byId('farmMapHint').textContent=next==='select'?'ALAT: PILIH OBJEK':next==='erase'?'ALAT: HAPUS':'ALAT: ELEVASI';status(next==='select'?'Ketuk objek untuk mengatur ukurannya.':'Ketuk objek untuk menghapus.');render();}
  byId('farmSelect').addEventListener('click',function(){setTool('select');});byId('farmErase').addEventListener('click',function(){setTool('erase');});
  byId('farmPan').addEventListener('click',function(){panning=true;tool='moveObject';canvas.style.cursor='grab';status('Pilih dan seret objek ke petak tujuan. Geser peta dengan dua jari.');render();});
  byId('farmElevationTool').addEventListener('change',function(){if(this.value){setTool(this.value);byId('farmMapHint').textContent='ALAT: '+this.options[this.selectedIndex].text.toUpperCase();status('Ketuk atau seret pada petak. Ketinggian 0–5; tangga menghubungkan beda satu tingkat.');}});
  function changeSize(dw,dh){if(!selectedObject)return;var found=M.objectAt(design,selectedObject.x,selectedObject.y);if(!found){selectedObject=null;render();return;}var sz=M.dims(found.object),before=snapshot();if(M.resize(design,found.x,found.y,sz.width+dw,sz.height+dh)){pushUndo(before);miniDirty=true;status('Ukuran objek diperbarui.');}else status('Ukuran tidak dapat diubah: periksa batas, tanah, karakter atau objek lain.');render();}
  byId('farmWidthIn').addEventListener('click',function(){changeSize(1,0);});byId('farmWidthOut').addEventListener('click',function(){changeSize(-1,0);});byId('farmHeightIn').addEventListener('click',function(){changeSize(0,1);});byId('farmHeightOut').addEventListener('click',function(){changeSize(0,-1);});
  byId('farmTilt').addEventListener('input',function(){var angle=Number(this.value);if(!Number.isInteger(angle)||angle<0||angle>60)return;if(tiltBefore===null)tiltBefore=snapshot();design.cameraTilt=angle;Camera.tilt(camera,angle);byId('farmTiltValue').textContent=angle+'°';render();});
  byId('farmTilt').addEventListener('change',function(){if(tiltBefore!==null){pushUndo(tiltBefore);tiltBefore=null;status('Kemiringan kamera diperbarui.');}});
  function setZoom(delta){var i=Camera.ZOOMS.indexOf(camera.zoom),z=Camera.ZOOMS[Math.max(0,Math.min(Camera.ZOOMS.length-1,i+delta))];Camera.zoom(camera,z);render();}
  byId('farmZoomIn').addEventListener('click',function(){if(mode==='edit')setZoom(1);});byId('farmZoomOut').addEventListener('click',function(){if(mode==='edit')setZoom(-1);});
  canvas.addEventListener('pointerdown',function(e){
    if(e.button!==0)return;e.preventDefault();canvas.focus();canvas.setPointerCapture(e.pointerId);pointers.set(e.pointerId,{x:e.clientX,y:e.clientY});
    if(pointers.size===2){if(stroke!==null){design=M.validate(JSON.parse(stroke));stroke=null;miniDirty=true;}dragObject=null;var a=Array.from(pointers.values());gesture={x:(a[0].x+a[1].x)/2,y:(a[0].y+a[1].y)/2};render();return;}
    if(pointers.size>1)return;var p=point(e);if(mode==='edit'&&(panning||tool==='select'||tool==='erase')&&(!within(p)||!M.objectAt(design,p.x,p.y))){var b=canvas.getBoundingClientRect(),sx=(e.clientX-b.left)/b.width*Camera.WIDTH,sy=(e.clientY-b.top)/b.height*Camera.HEIGHT;for(var i=objectHits.length-1;i>=0;i--){var hit=objectHits[i];if(sx>=hit.left&&sx<hit.left+hit.w&&sy>=hit.top&&sy<hit.top+hit.h){p={x:hit.x,y:hit.y};break;}}}if(!within(p))return;
    if(mode==='edit'&&panning){var found=M.objectAt(design,p.x,p.y);if(found){selectedObject={x:found.x,y:found.y};dragObject={x:found.x,y:found.y,dx:p.x-found.x,dy:p.y-found.y,before:snapshot()};status('Seret objek ke petak tujuan.');}else status('Pilih objek untuk digeser.');render();return;}
    stroke=mode==='edit'?snapshot():null;lastCell=p.x+','+p.y;act(p.x,p.y);
  });
  canvas.addEventListener('pointermove',function(e){
    if(!pointers.has(e.pointerId))return;pointers.set(e.pointerId,{x:e.clientX,y:e.clientY});
    if(gesture&&pointers.size>=2){var a=Array.from(pointers.values()),x=(a[0].x+a[1].x)/2,y=(a[0].y+a[1].y)/2,b=canvas.getBoundingClientRect();Camera.shift(camera,-(x-gesture.x)*Camera.WIDTH/b.width/camera.zoom,-(y-gesture.y)*Camera.HEIGHT/b.height/camera.zoom/Camera.factor(camera));gesture={x:x,y:y};render();return;}
    if(gesture||dragObject||mode!=='edit'||tool==='select')return;var p=point(e),key=p.x+','+p.y;if(!within(p)||!lastCell||key===lastCell)return;
    var parts=lastCell.split(','),x=Number(parts[0]),y=Number(parts[1]),dx=Math.abs(p.x-x),dy=Math.abs(p.y-y),sx=x<p.x?1:-1,sy=y<p.y?1:-1,err=dx-dy;
    while(x!==p.x||y!==p.y){var twice=2*err;if(twice>-dy){err-=dy;x+=sx;}if(twice<dx){err+=dx;y+=sy;}act(x,y);}lastCell=key;
  });
  function endStroke(e){
    if(dragObject&&!gesture&&e.type==='pointerup'){var p=point(e),tx=p.x-dragObject.dx,ty=p.y-dragObject.dy;if(M.moveObject(design,dragObject.x,dragObject.y,tx,ty)){selectedObject={x:tx,y:ty};pushUndo(dragObject.before);miniDirty=true;status('Objek dipindahkan.');}else status('Objek tidak dipindahkan: periksa batas, permukaan dan tabrakan.');render();}
    dragObject=null;if(stroke!==null){pushUndo(stroke);stroke=null;}lastCell='';pointers.delete(e.pointerId);if(!pointers.size)gesture=null;panLast=null;
  }
  canvas.addEventListener('pointerup',endStroke);canvas.addEventListener('pointercancel',endStroke);canvas.addEventListener('lostpointercapture',function(e){pointers.delete(e.pointerId);if(!pointers.size)gesture=null;});
  canvas.addEventListener('keydown',function(e){var dx=e.key==='ArrowLeft'?-1:e.key==='ArrowRight'?1:0,dy=e.key==='ArrowUp'?-1:e.key==='ArrowDown'?1:0;if(dx||dy){e.preventDefault();cursor.x=Math.max(0,Math.min(M.SIZE-1,cursor.x+dx));cursor.y=Math.max(0,Math.min(M.SIZE-1,cursor.y+dy));var cell=(simulation||design).cells[cursor.y*M.SIZE+cursor.x], names={grass:'rumput',stone:'batu',soil:'tanah',sand:'pasir',path:'jalan',water:'air'};status('Petak '+(cursor.x+1)+', '+(cursor.y+1)+': '+names[cell.ground]+(cell.object?', '+names[cell.object.type]:'')+'.');render();}else if(e.key==='Enter'||e.key===' '){e.preventDefault();var before=snapshot();act(cursor.x,cursor.y);if(mode==='edit')pushUndo(before);}});
  canvas.addEventListener('focus',render);canvas.addEventListener('blur',render);
  byId('farmTheme').addEventListener('click',function(){theme=theme==='light'?'dark':'light';root.dataset.theme=theme;this.querySelector('span').textContent=theme==='light'?'Tema gelap':'Tema terang';this.firstChild.nodeValue=theme==='light'?'☾ ':'☀ ';miniDirty=true;makePalette();render();});
  var wrap=root.parentElement, gameTab=byId('tabFarmEditor'),homeTab=byId('tabHome'),superTab=byId('tabSuper');
  if(gameTab&&homeTab&&superTab){
  gameTab.addEventListener('click',function(){if(!byId('notesPage').hidden&&window.notesConfirmLeave&&!window.notesConfirmLeave())return;wrap.classList.add('farm-mode');root.hidden=false;gameTab.classList.add('active');gameTab.setAttribute('aria-pressed','true');[homeTab,superTab].forEach(function(t){t.classList.remove('active');t.setAttribute('aria-pressed','false');});render();});
  [homeTab,superTab].forEach(function(t){t.addEventListener('click',function(){if(root.hidden)return;root.hidden=true;wrap.classList.remove('farm-mode');gameTab.classList.remove('active');gameTab.setAttribute('aria-pressed','false');if(mode==='play')setMode('edit',true);});});
  }
  if(theme==='dark'){byId('farmTheme').querySelector('span').textContent='Tema terang';byId('farmTheme').firstChild.nodeValue='☀ ';}
  root.dataset.mode='edit';refreshSelects();loadCrop();makePalette();makeActions();updateSideTabs();refreshHistory();updateSaveHint();render();
  Character.onAssetsChanged(function(){makePalette();render();if(Character.status()==='error')status('Gambar karakter tidak dapat dimuat; sprite cadangan digunakan.');});
  Art.onAssetsChanged(function(){makePalette();render();if(Art.status()==='error')status('Gambar objek tidak dapat dimuat; gambar cadangan digunakan.');});
  setInterval(function(){if(mode==='play'&&!root.hidden)render();},1000);
})();

/* Real orthographic WebGL scene: solid terrain, cliffs and block-built objects. */
(function(root){
  'use strict';
  var T=root.THREE;if(!T)return;
  function create(){
    var renderer;try{renderer=new T.WebGLRenderer({antialias:true,alpha:false,preserveDrawingBuffer:true});}catch(e){return null;}
    renderer.setPixelRatio(1);renderer.setSize(612,1360,false);renderer.outputColorSpace=T.SRGBColorSpace;
    var scene=new T.Scene(),camera=new T.OrthographicCamera(),ray=new T.Raycaster(),ground=[],objects=[],box=new T.BoxGeometry(1,1,1),materials={};
    var roofShape=new T.Shape();roofShape.moveTo(-.5,0);roofShape.lineTo(.5,0);roofShape.lineTo(0,1);roofShape.closePath();var roofGeometry=new T.ExtrudeGeometry(roofShape,{depth:1,bevelEnabled:false});roofGeometry.translate(0,0,-.5);
    var palette={grass:0xa9b47a,soil:0xb68c77,furrow:0x98766a,path:0xd4c8aa,water:0x87a5a3,ripple:0xb6cbc0,cliff:0x997f6c,tree:0x6e895f,tree2:0x92a675,trunk:0x806659,wall:0xd9c7a1,roof:0xa97970,door:0x806559,window:0x9db8b7,skin:0xe2bca0,hair:0x443f3d,shirt:0xeee1c4,pants:0x728894,shoe:0x554e49,ink:0x343d35,blush:0xc99082,ramp:0xd2bc90};
    Object.keys(palette).forEach(function(k){materials[k]=new T.MeshLambertMaterial({color:palette[k]});});
    scene.background=new T.Color(0xc4caae);scene.add(new T.HemisphereLight(0xf6f0dc,0x8c8875,2));var light=new T.DirectionalLight(0xfff4dc,1.6);light.position.set(-400,900,600);scene.add(light);
    var group=new T.Group();scene.add(group);
    function add(kind,x,y,z,w,h,d,geometry){var m=new T.Mesh(geometry||box,materials[kind]);m.position.set(x,y+h/2,z);m.scale.set(w,h,d);group.add(m);return m;}
    function player(x,z,h,dir,pose,frame){var t=256,walk=pose==='walk'&&frame%2?12:0; // short body, broad head and dark hair
      var g=new T.Group();group.add(g);g.position.set(x,h,z);g.rotation.y=dir==='up'?Math.PI:dir==='left'?-Math.PI/2:dir==='right'?Math.PI/2:0;
      function part(k,x,y,z,w,hh,d){var m=new T.Mesh(box,materials[k]);m.position.set(x,y+hh/2,z);m.scale.set(w,hh,d);g.add(m);}
      part('shoe',-25,0,walk,37,20,50);part('shoe',25,0,-walk,37,20,50);part('pants',0,20,0,85,42,45);part('shirt',0,62,0,94,60,48);part('skin',-57,64,walk/2,20,45,25);part('skin',57,64,(pose==='plant'||pose==='water'||pose==='harvest')?25:-walk/2,20,45,25);part('skin',0,122,0,110,92,69);part('hair',0,197,-1,116,30,75);part('hair',0,151,-33,115,65,12);part('hair',-44,177,35,27,28,8);part('hair',0,185,36,60,18,8);part('hair',43,180,35,25,25,8);part('hair',-50,206,-4,26,16,70);part('ink',-26,155,36,9,15,3);part('ink',26,155,36,9,15,3);part('blush',-41,144,36,14,7,3);part('blush',41,144,36,14,7,3);part('pants',-25,82,25,12,38,4);part('pants',25,82,25,12,38,4);part('pants',0,62,25,68,26,4);
    }
    function build(d,c,opts){
      while(group.children.length){var child=group.children[0];group.remove(child);if(child.isInstancedMesh)child.dispose();}ground=[];objects=[];
      var z=c.zoom,angle=Math.max(.001,c.tilt*Math.PI/180),width=1224/z,height=2720/z,fac=Math.cos(angle),cx=c.x+width/2,cz=c.y+height/fac/2;
      camera.left=-width/2;camera.right=width/2;camera.top=height/2;camera.bottom=-height/2;camera.near=1;camera.far=100000;camera.position.set(cx,30000*Math.cos(angle),cz+30000*Math.sin(angle));camera.up.set(0,0,-1);camera.lookAt(cx,0,cz);camera.updateProjectionMatrix();camera.updateMatrixWorld();
      var left=Math.max(0,Math.floor(c.x/256)-2),right=Math.min(100,Math.ceil((c.x+width)/256)+2),top=Math.max(0,Math.floor(c.y/256)-5),bottom=Math.min(100,Math.ceil((c.y+height/fac)/256)+5),groups={grass:[],soil:[],path:[],water:[]};
      for(var y=top;y<bottom;y++)for(var x=left;x<right;x++){var cell=d.cells[y*100+x];groups[cell.ground].push({x:x,y:y,e:cell.elevation||0});}
      var dummy=new T.Object3D();Object.keys(groups).forEach(function(type){var data=groups[type];if(!data.length)return;var mesh=new T.InstancedMesh(box,[materials.cliff,materials.cliff,materials[type],materials.cliff,materials.cliff,materials.cliff],data.length);mesh.userData.cells=data;data.forEach(function(v,i){var h=24+v.e*96;dummy.position.set((v.x+.5)*256,(h-24)/2,(v.y+.5)*256);dummy.scale.set(255,h,255);dummy.updateMatrix();mesh.setMatrixAt(i,dummy.matrix);});mesh.instanceMatrix.needsUpdate=true;group.add(mesh);ground.push(mesh);});
      // Low-contrast geometric details keep the scene calm without extra textures.
      function details(kind,data,place){if(!data.length)return;var m=new T.InstancedMesh(box,materials[kind],data.length);data.forEach(function(v,i){var p=place(v);dummy.position.set(p[0],p[1],p[2]);dummy.scale.set(p[3],p[4],p[5]);dummy.updateMatrix();m.setMatrixAt(i,dummy.matrix);});m.instanceMatrix.needsUpdate=true;group.add(m);}
      details('furrow',groups.soil,function(v){return [(v.x+.5)*256,v.e*96+1,(v.y+.5)*256,170,3,170];});
      details('ripple',groups.water,function(v){return [(v.x+.5)*256,v.e*96+2,(v.y+.5)*256,100,3,6];});
      var tufts=groups.grass.filter(function(v){return (v.x*19+v.y*7)%13===0;});details('tree2',tufts,function(v){return [(v.x+.34)*256,v.e*96+5,(v.y+.60)*256,14,10,14];});
      for(var yy=Math.max(0,top-10);yy<bottom;yy++)for(var xx=Math.max(0,left-10);xx<right;xx++){var cell=d.cells[yy*100+xx],level=cell.elevation||0,h=level*96,o=cell.object,X=(xx+.5)*256,Z=(yy+.5)*256;
        // Build real steps on the lower tile towards each connected higher tile.
        // Movement uses exactly the same one-level/ramp rule in the model.
        var connected=false;[[0,-1],[0,1],[-1,0],[1,0]].forEach(function(dir){var nx=xx+dir[0],ny=yy+dir[1];if(nx<0||ny<0||nx>=100||ny>=100)return;var other=d.cells[ny*100+nx];if((other.elevation||0)!==level+1||(!cell.ramp&&!other.ramp))return;connected=true;for(var k=0;k<4;k++){var offset=-96+k*64,stepHeight=(4-k)*24;add('ramp',X+dir[0]*(-offset),h+12,Z+dir[1]*(-offset),dir[0]?64:120,stepHeight,dir[0]?120:64);}});
        if(cell.ramp&&!connected){add('ramp',X,h+13,Z,80,4,120);}

        if(!o)continue;var start=group.children.length;var w=(o.width||1)*256,depth=(o.height||1)*256;X=xx*256+w/2;Z=yy*256+depth/2;
        if(o.type==='house'){add('wall',X,h,Z,w*.72,240,depth*.68);add('roof',X,h+225,Z,w*.92,135,depth*.85,roofGeometry).position.y=h+225;add('door',X,h,Z+depth*.35,w*.16,125,12);add('window',X-w*.22,h+110,Z+depth*.35,w*.15,60,12);}
        else if(o.type==='tree'){add('trunk',X,h,Z,Math.min(w*.2,70),240,Math.min(depth*.2,70));add('tree',X,h+175,Z,w*.76,160,depth*.76);add('tree2',X,h+290,Z,w*.60,120,depth*.60);add('tree2',X-w*.20,h+230,Z+depth*.12,w*.35,95,depth*.34);}
        else {var stage=opts.stage(cell);add('tree',X,h,Z,25,55+stage*25,25);add('tree2',X,h+40,Z,100,30+stage*15,70);}
        for(var n=start;n<group.children.length;n++){group.children[n].userData.anchor={x:xx,y:yy};objects.push(group.children[n]);}
      }
      var p=opts.position,x0=Math.max(0,Math.min(99,Math.floor(p.x))),y0=Math.max(0,Math.min(99,Math.floor(p.y))),x1=Math.min(99,x0+1),y1=Math.min(99,y0+1),fx=p.x-x0,fy=p.y-y0;
      function elevation(x,y){return d.cells[y*100+x].elevation||0;}
      var h0=elevation(x0,y0)*(1-fx)+elevation(x1,y0)*fx,h1=elevation(x0,y1)*(1-fx)+elevation(x1,y1)*fx;player((p.x+.5)*256,(p.y+.5)*256,(h0*(1-fy)+h1*fy)*96,opts.direction,opts.pose,opts.frame);
      if(opts.selected){var sel=opts.selected,sz=opts.selectedSize;add('ink',(sel.x+sz.width/2)*256,(d.cells[sel.y*100+sel.x].elevation||0)*96+3,sel.y*256+4,sz.width*256,5,8);add('ink',sel.x*256+4,(d.cells[sel.y*100+sel.x].elevation||0)*96+3,(sel.y+sz.height/2)*256,8,5,sz.height*256);}
      renderer.render(scene,camera);return renderer.domElement;
    }
    function pick(sx,sy){ray.setFromCamera({x:sx/1224*2-1,y:1-sy/2720*2},camera);var hits=ray.intersectObjects(ground,false);if(!hits.length)return null;var item=hits[0].object.userData.cells[hits[0].instanceId];return {x:item.x,y:item.y};}
    function pickObject(sx,sy){ray.setFromCamera({x:sx/1224*2-1,y:1-sy/2720*2},camera);var hits=ray.intersectObjects(objects,false),floors=ray.intersectObjects(ground,false);return hits.length&&(!floors.length||hits[0].distance<=floors[0].distance+.01)?hits[0].object.userData.anchor:null;}
    return {render:build,pick:pick,pickObject:pickObject};
  }
  root.Farm3D={create:create};
})(window);

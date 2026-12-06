/* Browser-only App Drawer fixture. The Android WebView never loads this file. */
(function(){
  'use strict';
  const samples=[
    ['Agenda','calendar'],['Browser','globe'],['Catatan','note'],['Cuaca','sun'],
    ['Email','mail'],['File','folder'],['Galeri','photo'],['Jam','clock'],
    ['Kalender','calendar'],['Kamera','camera'],['Kontak','user'],['Maps','pin'],
    ['Musik','music'],['Pesan','message'],['Pengaturan','gear'],['Perekam','mic'],
    ['Radio','radio'],['Telepon','phone'],['Toko','bag'],['Video','play'],
    ['Aplikasi Contoh Panjang','grid'],['Buku','book'],['Dompet','wallet'],['Kalkulator','calc'],
    ...Array.from({length:30},(_,i)=>['Contoh '+String(i+1).padStart(2,'0'),'grid'])
  ].sort((a,b)=>a[0].localeCompare(b[0],'id'));
  // Super App modules (browser fixture). Mirrors the built-in Android modules
  // (ModuleGridSurface / SuperModules) so search can find and open them here.
  // Same artwork the Android native grid draws (res/drawable/ic_module_*.xml,
  // ic_weather_sun.xml), stroke-only line glyphs tinted with the theme ink.
  const modules=[
    {id:'clock',label:'Jam Dunia',target:'openClockModule',shape:'<path d="M2,12a10,10 0 1,0 20,0a10,10 0 1,0 -20,0Z"/><path d="M12 6v6l4 2"/>'},
    {id:'calendar',label:'Kalender',target:'openCalendarModule',shape:'<path d="M8 2v4"/><path d="M16 2v4"/><path d="M5,4h14a2,2 0 0,1 2,2v14a2,2 0 0,1 -2,2h-14a2,2 0 0,1 -2,-2v-14a2,2 0 0,1 2,-2Z"/><path d="M3 10h18"/><path d="M8 14h.01"/><path d="M12 14h.01"/><path d="M16 14h.01"/><path d="M8 18h.01"/><path d="M12 18h.01"/><path d="M16 18h.01"/>'},
    {id:'weather',label:'Cuaca',target:'superWeather',shape:'<path d="M8,12a4,4 0 1,0 8,0a4,4 0 1,0 -8,0Z"/><path d="M12 2v2"/><path d="M12 20v2"/><path d="m4.93 4.93 1.41 1.41"/><path d="m17.66 17.66 1.41 1.41"/><path d="M2 12h2"/><path d="M20 12h2"/><path d="m6.34 17.66-1.41 1.41"/><path d="m19.07 4.93-1.41 1.41"/>'},
    {id:'timetable',label:'Jadwal Mengajar',target:'openTimetableModule',shape:'<path d="M5,4h14a2,2 0 0,1 2,2v14a2,2 0 0,1 -2,2h-14a2,2 0 0,1 -2,-2v-14a2,2 0 0,1 2,-2Z"/><path d="M16 2v4"/><path d="M3 10h18"/><path d="M8 2v4"/><path d="M17 14h-6"/><path d="M13 18H7"/><path d="M7 14h.01"/><path d="M17 18h.01"/>'},
    {id:'notes',label:'Catatan',target:'openNotesModule',shape:'<path d="M13.4 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-7.4"/><path d="M2 6h4"/><path d="M2 10h4"/><path d="M2 14h4"/><path d="M2 18h4"/><path d="M21.378 5.626a1 1 0 1 0-3.004-3.004l-5.01 5.012a2 2 0 0 0-.506.854l-.837 2.87a.5.5 0 0 0 .62.62l2.87-.837a2 2 0 0 0 .854-.506z"/>'},
    {id:'farm',label:'Game',target:'openFarmModule',shape:'<path d="M6,11L10,11"/><path d="M8,9L8,13"/><path d="M15,12L15.01,12"/><path d="M18,10L18.01,10"/><path d="M17.32 5H6.68a4 4 0 0 0-3.978 3.59c-.006.052-.01.101-.017.152C2.604 9.416 2 14.456 2 16a3 3 0 0 0 3 3c1 0 1.5-.5 2-1l1.414-1.414A2 2 0 0 1 9.828 16h4.344a2 2 0 0 1 1.414.586L17 18c.5.5 1 1 2 1a3 3 0 0 0 3-3c0-1.545-.604-6.584-.685-7.258-.007-.05-.011-.1-.017-.151A4 4 0 0 0 17.32 5z"/>'}
  ];
  const sampleShape={};for(const [name,shape] of samples)sampleShape[name]=shape;
  // Generic illustrations, deliberately not logos or actual installed apps.
  const shapes={
    calendar:'<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M7 3v4M17 3v4M3 10h18M8 14h2m4 0h2m-8 3h2"/>',
    globe:'<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3c-5 5-5 13 0 18M12 3c5 5 5 13 0 18"/>',
    note:'<rect x="4" y="3" width="16" height="18" rx="2"/><path d="M8 8h8M8 12h8M8 16h5"/>',
    sun:'<circle cx="12" cy="12" r="4"/><path d="M12 2v2m0 16v2M2 12h2m16 0h2M5 5l2 2m10 10 2 2M19 5l-2 2M7 17l-2 2"/>',
    mail:'<rect x="3" y="5" width="18" height="14" rx="2"/><path d="m4 7 8 6 8-6"/>',
    folder:'<path d="M3 6h7l2 2h9v11H3z"/>',
    photo:'<rect x="3" y="4" width="18" height="16" rx="2"/><circle cx="8" cy="9" r="1.5"/><path d="m4 17 5-5 3 3 2-2 5 5"/>',
    clock:'<circle cx="12" cy="12" r="9"/><path d="M12 7v5l4 3"/>',
    camera:'<path d="M4 7h3l2-3h6l2 3h3v12H4z"/><circle cx="12" cy="13" r="3"/>',
    user:'<circle cx="12" cy="8" r="4"/><path d="M4 21c0-5 3-7 8-7s8 2 8 7"/>',
    pin:'<path d="M12 21s-7-6-7-12a7 7 0 0 1 14 0c0 6-7 12-7 12z"/><circle cx="12" cy="9" r="2"/>',
    music:'<path d="M10 18V5l9-2v13M10 8l9-2"/><ellipse cx="7" cy="18" rx="3" ry="2"/><ellipse cx="16" cy="16" rx="3" ry="2"/>',
    message:'<path d="M4 4h16v12H9l-5 4z"/><path d="M8 9h8m-8 3h6"/>',
    gear:'<circle cx="12" cy="12" r="8"/><circle cx="12" cy="12" r="3"/><path d="M12 2v2m0 16v2M2 12h2m16 0h2"/>',
    mic:'<rect x="9" y="3" width="6" height="12" rx="3"/><path d="M6 11a6 6 0 0 0 12 0M12 17v4m-3 0h6"/>',
    radio:'<rect x="3" y="7" width="18" height="13" rx="2"/><path d="m6 7 10-4M7 11h6m-6 3h6"/><circle cx="17" cy="14" r="2"/>',
    phone:'<path d="M6 3 3 6c1 7 8 14 15 15l3-3-5-4-2 2c-3-1-5-3-6-6l2-2z"/>',
    bag:'<path d="M4 8h16l-1 13H5zM8 8V6a4 4 0 0 1 8 0v2"/>',
    play:'<rect x="3" y="5" width="18" height="14" rx="2"/><path d="m10 8 5 4-5 4z"/>',
    grid:'<rect x="3" y="3" width="7" height="7" rx="2"/><rect x="14" y="3" width="7" height="7" rx="2"/><rect x="3" y="14" width="7" height="7" rx="2"/><rect x="14" y="14" width="7" height="7" rx="2"/>',
    book:'<path d="M12 6C9 4 6 4 3 5v14c3-1 6-1 9 1 3-2 6-2 9-1V5c-3-1-6-1-9 1zm0 0v14"/>',
    wallet:'<rect x="3" y="5" width="18" height="15" rx="2"/><path d="M3 8h18m-5 4h5v4h-5z"/>',
    calc:'<rect x="5" y="3" width="14" height="18" rx="2"/><path d="M8 7h8M8 11h1m3 0h1m3 0h1M8 15h1m3 0h1m3 0h1M8 18h1m3 0h1m3 0h1"/>'
  };
  window.configureDrawerPreview=function(doc){
    const main=doc.querySelector('.super-app-surface'),notice=doc.querySelector('.drawer-preview-notice'),search=doc.getElementById('superSearchInput');
    if(!main||!notice||!search||main.querySelector('.drawer-preview-area'))return;
    notice.textContent='Aplikasi contoh · hanya preview, bukan aplikasi perangkat';
    const area=doc.createElement('section');area.className='drawer-preview-area';area.setAttribute('aria-label','Contoh tata letak App Drawer');
    const viewport=doc.createElement('div');viewport.className='drawer-preview-list';area.appendChild(viewport);
    const grid=doc.createElement('div');grid.className='drawer-preview-grid';grid.setAttribute('role','list');grid.setAttribute('tabindex','0');viewport.appendChild(grid);
    const empty=doc.createElement('p');empty.className='drawer-preview-empty';empty.hidden=true;empty.textContent='Tidak ada aplikasi contoh yang cocok.';viewport.appendChild(empty);
    const status=doc.createElement('span');status.className='drawer-preview-sr';status.setAttribute('role','status');area.appendChild(status);
    const dialog=doc.createElement('dialog');dialog.className='drawer-preview-dialog';main.appendChild(dialog);
    let page=0,capacity=25,matched=[],entries=[];
    function iconFor(label){
      const value=label.toLocaleLowerCase('id');
      if(value.includes('favorit'))return 'favorite';
      if(value.includes('kembali')||value.includes('asli'))return 'restore';
      if(value.includes('ganti'))return 'edit';
      if(value.includes('simpan'))return 'confirm';
      if(value.includes('sembunyikan'))return 'hidden';
      if(value.includes('tampilkan'))return 'show';
      if(value.includes('uninstall')||value.includes('hapus'))return 'delete';
      if(value.includes('tambah')||value.includes('baru'))return 'add';
      if(value.includes('batal')||value.includes('tutup')||value.includes('tidak'))return 'cancel';
      if(value.includes('buka'))return 'open';
      return '';
    }
    function button(label,action){const b=doc.createElement('button');b.type='button';b.textContent=label;const icon=iconFor(label);if(icon)b.dataset.icon=icon;b.addEventListener('click',action);dialog.appendChild(b);return b;}
    function title(text){
      dialog.replaceChildren();
      const header=doc.createElement('div');header.className='dialog-heading';
      const h=doc.createElement('h2');h.textContent=text;header.appendChild(h);
      const closeButton=doc.createElement('button');closeButton.type='button';closeButton.className='dialog-close';closeButton.dataset.icon='cancel';
      closeButton.setAttribute('aria-label','Tutup');closeButton.title='Tutup';closeButton.addEventListener('click',close);header.appendChild(closeButton);
      dialog.appendChild(header);
    }
    function close(){dialog.close();}
    function showDialog(){if(!dialog.open)dialog.showModal();}
    function setLabel(entry){
      entry.label.textContent=entry.name;
      if(entry.folder){entry.item.setAttribute('aria-label','Folder tersembunyi; buka folder');entry.badge.hidden=true;return;}
      entry.item.setAttribute('aria-label',entry.name+' · contoh; tekan lama untuk mengelola');entry.badge.hidden=!entry.favorite;
    }
    function actions(entry){
      title(entry.name+' · contoh');
      button('Ganti ikon',()=>{const input=doc.createElement('input');input.type='file';input.accept='image/*';input.addEventListener('change',()=>{const f=input.files&&input.files[0];if(f){if(entry.url)URL.revokeObjectURL(entry.url);entry.url=URL.createObjectURL(f);const img=doc.createElement('img');img.className='drawer-preview-icon';img.src=entry.url;img.alt='';entry.visual.replaceWith(img);entry.visual=img;}close();});input.click();});
      button('Ikon asli',()=>{if(entry.url){URL.revokeObjectURL(entry.url);entry.url=null;entry.visual.replaceWith(entry.svg);entry.visual=entry.svg;}close();});
      button('Ganti nama',()=>{title('Ganti nama contoh');const input=doc.createElement('input');input.maxLength=60;input.value=entry.name;input.setAttribute('aria-label','Nama contoh');dialog.appendChild(input);button('Simpan',()=>{entry.name=input.value.trim()||entry.original;setLabel(entry);close();filter();});button('Batal',close);input.focus();});
      button(entry.favorite?'Hapus favorit':'Tambah favorit',()=>{entry.favorite=!entry.favorite;setLabel(entry);close();});
      button('Sembunyikan',()=>{entry.hidden=true;close();filter();});
      button('Uninstall · simulasi',()=>{title('Uninstall hanya simulasi');const p=doc.createElement('p');p.textContent='Preview tidak dapat menghapus aplikasi perangkat.';dialog.appendChild(p);button('Tutup',close);});
      showDialog();
    }
    function showHidden(){
      title('Folder tersembunyi · contoh, tidak dikunci');const hidden=entries.filter(e=>e.hidden);
      if(!hidden.length){const p=doc.createElement('p');p.textContent='Belum ada aplikasi tersembunyi.';dialog.appendChild(p);}
      hidden.forEach(entry=>button(entry.name,()=>{title(entry.name+' · contoh');button('Tampilkan kembali di App Drawer',()=>{entry.hidden=false;close();filter();});button('Batal',close);}));
      button('Tutup',close);showDialog();
    }
    function addItem(name,shape,index,folder){
      const item=doc.createElement('div');item.className='drawer-preview-item';item.setAttribute('role','listitem');item.setAttribute('tabindex','0');
      if(folder){item.classList.add('drawer-preview-folder');item.dataset.folder='true';}
      const plate=doc.createElement('span');plate.className='drawer-preview-plate';
      const svg=doc.createElementNS('http://www.w3.org/2000/svg','svg');svg.setAttribute('viewBox','0 0 24 24');svg.setAttribute('aria-hidden','true');svg.classList.add('drawer-preview-icon');svg.innerHTML=shapes[shape];plate.appendChild(svg);
      const badge=doc.createElement('span');badge.className='drawer-preview-favorite';badge.setAttribute('aria-hidden','true');plate.appendChild(badge);
      const label=doc.createElement('span');label.className='drawer-preview-label';item.append(plate,label);grid.appendChild(item);
      const entry={name,original:name,item,svg,visual:svg,label,badge,hidden:false,favorite:false,url:null,folder:!!folder};entries.push(entry);setLabel(entry);
      if(folder){
        item.addEventListener('click',showHidden);
        item.addEventListener('contextmenu',e=>{e.preventDefault();showHidden();});
        item.addEventListener('keydown',e=>{if(e.key==='Enter'||e.key===' '||e.key==='ContextMenu'){e.preventDefault();showHidden();}});
        return;
      }
      let hold=null,start=null;item.addEventListener('pointerdown',e=>{if(!e.isPrimary)return;start={x:e.clientX,y:e.clientY};hold=setTimeout(()=>{hold=null;actions(entry);},500);});
      item.addEventListener('pointermove',e=>{if(start && Math.hypot(e.clientX-start.x,e.clientY-start.y)>10){clearTimeout(hold);hold=null;start=null;}});
      for(const type of ['pointerup','pointercancel'])item.addEventListener(type,()=>{clearTimeout(hold);hold=null;start=null;});
      item.addEventListener('contextmenu',e=>{e.preventDefault();actions(entry);});item.addEventListener('keydown',e=>{if(e.key==='Enter'||e.key===' '||e.key==='ContextMenu'){e.preventDefault();actions(entry);}});
    }
    samples.forEach(([name,shape],index)=>addItem(name,shape,index,false));
    addItem('Folder tersembunyi','folder',samples.length,true);
    main.insertBefore(area,main.querySelector('.shared-dock'));

    // Super App module fixture: icon-only plates, like the Android native grid.
    const modulesArea=doc.createElement('section');modulesArea.className='super-modules-area';modulesArea.setAttribute('aria-label','Modul Super App');
    const modulesViewport=doc.createElement('div');modulesViewport.className='module-preview-list';modulesArea.appendChild(modulesViewport);
    const modulesGrid=doc.createElement('div');modulesGrid.className='module-preview-grid';modulesGrid.setAttribute('role','list');modulesViewport.appendChild(modulesGrid);
    const hostDocument=()=>{try{return doc.defaultView.parent && doc.defaultView.parent.document;}catch(_){return null;}};
    const openHostTarget=id=>{const host=hostDocument();const target=host&&host.getElementById(id);if(target&&typeof target.click==='function')target.click();};
    function svgIcon(shape,className){const svg=doc.createElementNS('http://www.w3.org/2000/svg','svg');svg.setAttribute('viewBox','0 0 24 24');svg.setAttribute('aria-hidden','true');svg.classList.add(className||'drawer-preview-icon');svg.innerHTML=shape;return svg;}
    for(const mod of modules){
      const item=doc.createElement('div');item.className='module-preview-item';item.setAttribute('role','listitem');item.setAttribute('tabindex','0');item.setAttribute('aria-label',mod.label);item.title=mod.label;
      const plate=doc.createElement('span');plate.className='module-preview-plate';plate.appendChild(svgIcon(mod.shape,'module-preview-icon'));item.appendChild(plate);
      const activate=()=>openHostTarget(mod.target);
      item.addEventListener('click',activate);
      item.addEventListener('keydown',e=>{if(e.key==='Enter'||e.key===' '){e.preventDefault();activate();}});
      modulesGrid.appendChild(item);
    }
    main.insertBefore(modulesArea,main.querySelector('.shared-dock'));
    function fitModules(){
      try{
        const vs=doc.defaultView.getComputedStyle(modulesViewport);
        const cw=modulesViewport.clientWidth-parseFloat(vs.paddingLeft)-parseFloat(vs.paddingRight);
        if(cw<=0)return;
        const style=doc.defaultView.getComputedStyle(modulesGrid);
        const first=modulesGrid.children[0];if(!first)return;
        const plate=first.querySelector('.module-preview-plate');if(!plate)return;
        const plateHeight=plate.offsetHeight,plateWidth=plate.offsetWidth;if(plateHeight<=0||plateWidth<=0)return;
        const itemStyle=doc.defaultView.getComputedStyle(first);
        const paddingTop=parseFloat(itemStyle.paddingTop)||0,paddingBottom=parseFloat(itemStyle.paddingBottom)||0;
        const columnGap=parseFloat(style.columnGap)||0,columnWidth=parseFloat(style.gridTemplateColumns.split(' ').filter(Boolean)[0])||0;
        const limits=dims();
        const horizontalPlateGap=limits.columns>1?Math.max(0,columnWidth-plateWidth+columnGap):columnGap+paddingTop+paddingBottom;
        const gap=limits.columns>1?Math.max(0,horizontalPlateGap-paddingTop-paddingBottom):columnGap;
        if(Math.abs((parseFloat(style.rowGap)||0)-gap)>.01)modulesGrid.style.rowGap=gap+'px';
      }catch(_){}
    }
    function render(){
      const total=Math.max(1,Math.ceil(matched.length/capacity));page=Math.max(0,Math.min(page,total-1));
      for(const entry of entries)entry.item.hidden=true;
      matched.slice(page*capacity,(page+1)*capacity).forEach(entry=>entry.item.hidden=false);
      empty.hidden=matched.length!==0;status.textContent='Halaman '+(page+1)+' dari '+total;
      area.dataset.page=String(page+1);area.dataset.pages=String(total);area.dataset.capacity=String(capacity);
    }
    function dims(){
      let columns=6,rows=9;
      try { const c=parseInt(doc.defaultView.localStorage.getItem('gt30-shared-grid-columns'),10),r=parseInt(doc.defaultView.localStorage.getItem('gt30-shared-grid-rows'),10); if(isFinite(c))columns=Math.max(5,Math.min(8,c)); if(isFinite(r))rows=Math.max(7,Math.min(12,r)); } catch (_) {}
      return {columns,rows};
    }
    function layout(){
      fitModules();
      const viewportStyle=doc.defaultView.getComputedStyle(viewport);
      const contentWidth=viewport.clientWidth-parseFloat(viewportStyle.paddingLeft)-parseFloat(viewportStyle.paddingRight);
      const contentHeight=viewport.clientHeight-parseFloat(viewportStyle.paddingTop)-parseFloat(viewportStyle.paddingBottom);
      if(contentWidth<=0 || contentHeight<=0)return;
      const limits=dims(),style=doc.defaultView.getComputedStyle(grid);
      const first=grid.children[0],itemStyle=doc.defaultView.getComputedStyle(first);
      // Used pixel dimensions: CSS zoom on the outer preview scales the whole
      // phone, but the fixture works in the frame's own layout pixels.
      const plate=first.querySelector('.drawer-preview-plate');
      const plateHeight=plate.offsetHeight,plateWidth=plate.offsetWidth;
      if(!itemStyle || plateHeight<=0 || plateWidth<=0)return;
      const paddingTop=parseFloat(itemStyle.paddingTop),paddingBottom=parseFloat(itemStyle.paddingBottom);
      const itemHeight=plateHeight+paddingTop+paddingBottom;
      // Stretched 1fr columns can make the horizontal plate gap wider than
      // column-gap. Give rows the same visible gap between plates.
      const columnGap=parseFloat(style.columnGap)||0,columnWidth=parseFloat(style.gridTemplateColumns.split(' ').filter(Boolean)[0])||0;
      const horizontalPlateGap=limits.columns>1?Math.max(0,columnWidth-plateWidth+columnGap):columnGap+paddingTop+paddingBottom;
      // Match the visible plate gaps exactly; item padding already contributes
      // to both axes, so only the grid row gap needs correcting.
      const gap=limits.columns>1?Math.max(0,horizontalPlateGap-paddingTop-paddingBottom):columnGap;
      if(Math.abs((parseFloat(style.rowGap)||0)-gap)>.01)grid.style.rowGap=gap+'px';
      const rows=Math.max(1,Math.min(limits.rows,Math.floor((contentHeight+gap)/(itemHeight+gap))));
      const old=page*capacity;capacity=limits.columns*rows;page=Math.floor(old/capacity);render();
    }
    function filter(){
      const query=search.value.toLocaleLowerCase('id');
      matched=entries.filter(entry=>!entry.folder && !entry.hidden && entry.name.toLocaleLowerCase('id').includes(query)).sort((a,b)=>a.name.localeCompare(b.name,'id'));
      const folder=entries.find(entry=>entry.folder);
      if(folder && (!query || folder.name.toLocaleLowerCase('id').includes(query)))matched.push(folder);
      page=0;render();layout();
    }
    function move(delta){
      const old=page,total=Math.max(1,Math.ceil(matched.length/capacity));
      if(delta>0 && page+1>=total)return false;
      if(delta<0 && page<=0)return false;
      page=Math.max(0,Math.min(page+delta,total-1));render();return page!==old;
    }
    function moveOrSuper(delta){
      if(move(delta))return true;
      try{if(doc.defaultView.parent!==doc.defaultView && doc.defaultView.parent.openSuperFromDrawer){doc.defaultView.parent.openSuperFromDrawer();return true;}}catch(ignored){}
      return false;
    }
    // Cross-page suggestion dropdown for the shared search field (both pages).
    const suggestions=doc.getElementById('superSuggestions');
    const isDrawerMode=()=>/drawer/.test(doc.location.hash||'');
    function pickApp(entry,keepQuery){
      if(isDrawerMode()){
        entry.item.classList.add('drawer-preview-picked');
        entry.item.scrollIntoView({block:'nearest',behavior:'smooth'});
        doc.defaultView.setTimeout(()=>entry.item.classList.remove('drawer-preview-picked'),1600);
        return;
      }
      // The browser fixture cannot launch an example app; jump to the App
      // Drawer with the query applied so the match stays visible.
      const parentWindow=doc.defaultView.parent;
      try{const nav=parentWindow && parentWindow.gt30ShellNav;if(nav && typeof nav.openDrawer==='function'){nav.openDrawer(true);return;}}catch(_){}
    }
    function renderSuggestions(){
      if(!suggestions)return;
      const query=search.value.trim().toLocaleLowerCase('id');
      suggestions.replaceChildren();
      if(!query){suggestions.hidden=true;return;}
      const rows=[];
      const usedLabels=new Set();
      for(const mod of modules){if(mod.label.toLocaleLowerCase('id').includes(query)){rows.push({label:mod.label,shape:mod.shape,keepQuery:false,action:()=>openHostTarget(mod.target)});usedLabels.add(mod.label.toLocaleLowerCase('id'));}}
      if('setelan'.includes(query)){rows.push({label:'Setelan',shape:shapes.gear,keepQuery:false,action:()=>{const parentWindow=doc.defaultView.parent;try{const nav=parentWindow&&parentWindow.gt30ShellNav;if(nav&&typeof nav.openSharedSettings==='function'){nav.openSharedSettings();return;}}catch(_){}const gear=doc.getElementById('openSettings');if(gear)gear.click();}});usedLabels.add('setelan');}
      for(const entry of entries){if(entry.folder||entry.hidden)continue;const key=entry.name.toLocaleLowerCase('id');if(!key.includes(query))continue;if(usedLabels.has(key))continue;rows.push({label:entry.name,shape:shapes[sampleShape[entry.original]]||shapes.grid,keepQuery:true,action:()=>pickApp(entry,true)});}
      const shown=rows.slice(0,6);
      if(!shown.length){const note=doc.createElement('p');note.className='none';note.textContent='Tidak ada hasil.';suggestions.appendChild(note);}
      else for(const row of shown){
        const button=doc.createElement('button');button.type='button';button.setAttribute('aria-label',row.label);
        const icon=svgIcon(row.shape,'suggestion-icon');button.appendChild(icon);
        const text=doc.createElement('span');text.textContent=row.label;button.appendChild(text);
        button.addEventListener('click',()=>{suggestions.hidden=true;if(!row.keepQuery){search.value='';search.dispatchEvent(new Event('input'));}row.action();});
        suggestions.appendChild(button);
      }
      suggestions.hidden=false;
    }
    if(suggestions){
      search.addEventListener('input',renderSuggestions);
      search.addEventListener('keydown',e=>{
        if(e.key!=='Escape')return;
        if(search.value){e.stopPropagation();search.value='';search.dispatchEvent(new Event('input'));}
        suggestions.hidden=true;
      });
    }

    grid.addEventListener('keydown',e=>{if(e.target!==grid)return;if(e.key==='ArrowLeft'){moveOrSuper(1);e.preventDefault();}else if(e.key==='ArrowRight'){moveOrSuper(-1);e.preventDefault();}});
    search.addEventListener('input',filter);
    new doc.defaultView.ResizeObserver(layout).observe(viewport);
    doc.defaultView.addEventListener('hashchange',()=>doc.defaultView.requestAnimationFrame(layout));
    new doc.defaultView.MutationObserver(()=>doc.defaultView.requestAnimationFrame(layout)).observe(doc.documentElement,{attributes:true,attributeFilter:['data-button-size','data-grid-columns','data-grid-rows']});
    doc.drawerPreviewMove=move;doc.drawerPreviewReset=()=>{page=0;render();doc.defaultView.requestAnimationFrame(layout);};filter();
  };
})();

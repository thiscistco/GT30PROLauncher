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
    const grid=doc.createElement('div');grid.className='drawer-preview-grid';grid.setAttribute('role','list');area.appendChild(grid);
    const empty=doc.createElement('p');empty.className='drawer-preview-empty';empty.hidden=true;empty.textContent='Tidak ada aplikasi contoh yang cocok.';area.appendChild(empty);
    const nav=doc.createElement('nav');nav.className='drawer-preview-pagination';nav.setAttribute('aria-label','Halaman aplikasi contoh');
    const prev=doc.createElement('button'),next=doc.createElement('button'),label=doc.createElement('output');prev.type=next.type='button';prev.textContent='‹';next.textContent='›';prev.setAttribute('aria-label','Halaman aplikasi sebelumnya');next.setAttribute('aria-label','Halaman aplikasi berikutnya');label.setAttribute('aria-live','polite');nav.append(prev,label,next);
    samples.forEach(([name,shape],index)=>{
      const item=doc.createElement('div');item.className='drawer-preview-item';item.setAttribute('role','listitem');item.setAttribute('aria-label',name+' · contoh, tidak dapat dibuka');
      const plate=doc.createElement('span');plate.className='drawer-preview-plate';
      const svg=doc.createElementNS('http://www.w3.org/2000/svg','svg');svg.setAttribute('viewBox','0 0 24 24');svg.setAttribute('aria-hidden','true');svg.classList.add('drawer-preview-icon','sample-color-'+(index%6));
      // All markup comes from the fixed local shapes table, never from input.
      svg.innerHTML=shapes[shape];plate.appendChild(svg);
      const label=doc.createElement('span');label.className='drawer-preview-label';label.textContent=name;
      item.append(plate,label);grid.appendChild(item);
    });
    main.insertBefore(area,main.querySelector('.shared-dock'));main.insertBefore(nav,main.querySelector('.shared-dock'));
    let page=0,capacity=25,matched=[];
    function render(){
      const total=Math.max(1,Math.ceil(matched.length/capacity));page=Math.max(0,Math.min(page,total-1));
      for(const item of grid.children)item.hidden=true;
      matched.slice(page*capacity,(page+1)*capacity).forEach(item=>item.hidden=false);
      empty.hidden=matched.length!==0;prev.disabled=page===0;next.disabled=total<=1;next.setAttribute('aria-label',page===total-1 && total>1?'Kembali ke halaman aplikasi pertama':'Halaman aplikasi berikutnya');label.textContent='Halaman '+(page+1)+' / '+total;
      area.dataset.page=String(page+1);area.dataset.pages=String(total);area.dataset.capacity=String(capacity);
    }
    function layout(){
      if(!area.clientWidth || !area.clientHeight)return;
      const style=doc.defaultView.getComputedStyle(grid),columns=style.gridTemplateColumns.split(' ').filter(Boolean).length;
      const first=grid.children[0],itemStyle=doc.defaultView.getComputedStyle(first),scale=parseFloat(doc.defaultView.getComputedStyle(doc.documentElement).getPropertyValue('--icon-scale'))||1;
      const labelStyle=doc.defaultView.getComputedStyle(first.querySelector('.drawer-preview-label'));
      const itemHeight=48*scale+parseFloat(itemStyle.paddingTop)+parseFloat(itemStyle.paddingBottom)+parseFloat(labelStyle.marginTop)+parseFloat(labelStyle.lineHeight);
      const gap=parseFloat(style.rowGap)||0,rows=Math.max(1,Math.min(5,Math.floor((area.clientHeight+gap)/(itemHeight+gap))));
      const old=page*capacity;capacity=Math.max(1,Math.min(5,columns))*rows;page=Math.floor(old/capacity);render();
    }
    function filter(){const query=search.value.toLocaleLowerCase('id');matched=Array.from(grid.children).filter(item=>item.textContent.toLocaleLowerCase('id').includes(query));page=0;render();layout();}
    function move(delta){const old=page,total=Math.max(1,Math.ceil(matched.length/capacity));page=delta>0 && page+1>=total?0:Math.max(0,Math.min(page+delta,total-1));render();return page!==old;}
    prev.addEventListener('click',()=>move(-1));next.addEventListener('click',()=>move(1));
    search.addEventListener('input',filter);
    new doc.defaultView.ResizeObserver(layout).observe(area);
    doc.defaultView.addEventListener('hashchange',()=>doc.defaultView.requestAnimationFrame(layout));
    new doc.defaultView.MutationObserver(()=>doc.defaultView.requestAnimationFrame(layout)).observe(doc.documentElement,{attributes:true,attributeFilter:['data-button-size']});
    doc.drawerPreviewMove=move;doc.drawerPreviewReset=()=>{page=0;render();doc.defaultView.requestAnimationFrame(layout);};filter();
  };
})();

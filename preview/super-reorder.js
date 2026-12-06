/* Browser-only Super App fixture: free-cell grid with hold+drag, persisted positions.
   The Android WebView never loads this file. */
(function () {
  'use strict';
  const grid=document.getElementById('superGrid'); if(!grid) return;
  const sortKey='gt30_super_sort_v2', countKey='gt30_super_counts_v2', cellsKey='gt30_super_cells_v1';
  const MM=96/25.4, GAP=5*MM;
  const DEFAULT_IDS=['openClockModule','openCalendarModule','superWeather','openTimetableModule','openNotesModule','openFarmModule'];
  let mode='alphabetical',counts={},cells=[],pointerState=null,holdTimer=null,indicator=null;
  try { mode=localStorage.getItem(sortKey)==='frequent'?'frequent':'alphabetical';counts=JSON.parse(localStorage.getItem(countKey)||'{}') || {}; } catch (_) {}
  function clampDim(value,min,max,fallback){ const v=parseInt(value,10); return Number.isFinite(v)?Math.max(min,Math.min(max,v)):fallback; }
  function dims(){
    let columns=6,rows=9;
    try { columns=clampDim(localStorage.getItem('gt30-shared-grid-columns'),5,8,6); rows=clampDim(localStorage.getItem('gt30-shared-grid-rows'),7,12,9); } catch (_) {}
    return {columns,rows};
  }
  function label(item) { return item.id==='superWeather' ? 'Cuaca' : (item.getAttribute('aria-label') || ''); }
  function rank(id){ const i=DEFAULT_IDS.indexOf(id); return i<0?100+id.length:i; }
  function ids(){ const list=[]; Array.from(grid.children).forEach(el=>{ if(el.id && !el.classList.contains('drop-indicator')) list.push(el.id); }); return list.sort((a,b)=>rank(a)-rank(b) || a.localeCompare(b)); }
  function sortedIds(list){
    return list.slice().sort((a,b)=>{
      const ac=Number(counts[a])||0,bc=Number(counts[b])||0;
      return (mode==='frequent' ? bc-ac : 0) || String(labelFor(a)).localeCompare(String(labelFor(b)),'id',{sensitivity:'base'}) || a.localeCompare(b);
    });
  }
  function labelFor(id){ const el=document.getElementById(id); return el ? label(el) : id; }
  function loadCells(list,columns,rows){
    const cellCount=columns*rows,next=new Array(cellCount).fill(null);
    try { const saved=JSON.parse(localStorage.getItem(cellsKey)||'null');
      if(Array.isArray(saved)) saved.forEach((id,index)=>{ if(index<cellCount && id && list.includes(id) && !next.includes(id)) next[index]=id; });
    } catch (_) {}
    let dirty=false;
    sortedIds(list).forEach(id=>{ if(next.includes(id)) return; const i=next.indexOf(null); if(i>=0){ next[i]=id; dirty=true; } });
    if(dirty) persist(next);
    return next;
  }
  function persist(next){ try { localStorage.setItem(cellsKey,JSON.stringify(next)); } catch (_) {} }
  function arrange(){
    const {columns,rows}=dims();
    const list=ids();
    cells=loadCells(list,columns,rows);
    const width=grid.clientWidth || grid.parentElement.clientWidth; if(!width) return;
    const plate=Math.max(1,(width-(columns-1)*GAP)/columns);
    grid.style.setProperty('--super-plate',plate+'px');
    grid.style.setProperty('--super-block-height',(rows*plate+(rows-1)*GAP)+'px');
    cells.forEach((id,index)=>{ if(!id) return; const item=document.getElementById(id); if(!item) return;
      const col=index%columns,row=Math.floor(index/columns);
      item.style.left=(col*(plate+GAP))+'px'; item.style.top=(row*(plate+GAP))+'px';
    });
  }
  window.superArrange=arrange;
  function resort(){
    const {columns,rows}=dims(); const list=ids(); const cellCount=columns*rows; const next=new Array(cellCount).fill(null);
    sortedIds(list).forEach((id,i)=>{ if(i<cellCount) next[i]=id; });
    cells=next; persist(next);
    const width=grid.clientWidth || grid.parentElement.clientWidth;
    if(width) arrange();
  }
  function setMode(value) { mode=value; try{localStorage.setItem(sortKey,mode)}catch(_){}; resort(); update(); }
  const sort=document.getElementById('superSort');
  function update() {
    if(!sort)return;
    const text=mode==='frequent'?'Urutan favorit berdasarkan frekuensi; ketuk untuk abjad':'Urutan abjad; ketuk untuk favorit berdasarkan frekuensi';
    sort.setAttribute('aria-label',text);sort.title=text;sort.dataset.mode=mode;
  }
  if(sort) sort.addEventListener('click',()=>setMode(mode==='frequent'?'alphabetical':'frequent'));
  update();
  if(grid.addEventListener) grid.addEventListener('click',event=>{
    const item=event.target.closest('#superGrid > *');if(!item || !item.id)return;
    counts[item.id]=Math.min(Number.MAX_SAFE_INTEGER,Math.max(0,Number(counts[item.id])||0)+1);
    try { localStorage.setItem(countKey,JSON.stringify(counts)); } catch (_) {}
    if(mode==='frequent') update();
  },true);

  function cellFromPoint(x,y){
    const rect=grid.getBoundingClientRect(); const {columns,rows}=dims();
    const width=grid.clientWidth, plate=(width-(columns-1)*GAP)/columns, pitch=plate+GAP;
    const col=Math.max(0,Math.min(columns-1,Math.round((x-rect.left-plate/2)/pitch)));
    const row=Math.max(0,Math.min(rows-1,Math.round((y-rect.top-plate/2)/pitch)));
    return {index:row*columns+col, col, row};
  }
  function ensureIndicator(){
    if(indicator) return indicator;
    indicator=document.createElement('div'); indicator.className='drop-indicator'; indicator.setAttribute('aria-hidden','true'); grid.appendChild(indicator); return indicator;
  }
  function showIndicator(target){
    const {columns}=dims(); const item=ensureIndicator(); const plate=parseFloat(getComputedStyle(grid).getPropertyValue('--super-plate'))||40;
    const col=target.index%columns,row=Math.floor(target.index/columns); const pitch=plate+GAP;
    item.style.left=(col*pitch)+'px'; item.style.top=(row*pitch)+'px'; item.hidden=false;
  }
  function hideIndicator(){ if(indicator) indicator.hidden=true; }
  function clearPointer(){ pointerState=null; if(holdTimer){clearTimeout(holdTimer);holdTimer=null;} hideIndicator(); }
  grid.addEventListener('pointerdown',event=>{
    const item=event.target.closest('#superGrid > *'); if(!item || !item.id || item.classList.contains('drop-indicator')) return;
    if(event.isPrimary===false) return;
    const rect=item.getBoundingClientRect();
    pointerState={item,id:item.id,startX:event.clientX,startY:event.clientY,baseLeft:parseFloat(item.style.left)||item.offsetLeft,baseTop:parseFloat(item.style.top)||item.offsetTop,dragging:false,pointerId:event.pointerId};
    if(holdTimer) clearTimeout(holdTimer);
    try{item.setPointerCapture(event.pointerId);}catch(_){}
    holdTimer=setTimeout(()=>{ if(pointerState && pointerState.item===item){ pointerState.dragging=true; item.classList.add('dragging'); showIndicator(cellFromPoint(event.clientX,event.clientY)); } },400);
  });
  grid.addEventListener('pointermove',event=>{
    if(!pointerState || event.pointerId!==pointerState.pointerId) return;
    const state=pointerState;
    const dx=event.clientX-state.startX, dy=event.clientY-state.startY;
    if(!state.dragging){
      if(Math.hypot(dx,dy)>8){ if(holdTimer){clearTimeout(holdTimer);holdTimer=null;} }
      return;
    }
    event.preventDefault();
    const width=grid.clientWidth, {columns}=dims(); const plate=(width-(columns-1)*GAP)/columns;
    const left=Math.max(0,Math.min(grid.clientWidth-plate, state.baseLeft+dx));
    const top=Math.max(0,Math.min(grid.clientHeight-plate, state.baseTop+dy));
    state.item.style.left=left+'px'; state.item.style.top=top+'px';
    showIndicator(cellFromPoint(left+plate/2, top+plate/2));
  });
  function finish(event){
    if(!pointerState) return;
    const state=pointerState;
    if(state.dragging && event){
      const width=grid.clientWidth, {columns,rows}=dims(); const plate=(width-(columns-1)*GAP)/columns;
      const left=parseFloat(state.item.style.left)||state.baseLeft, top=parseFloat(state.item.style.top)||state.baseTop;
      const target=cellFromPoint(left+plate/2, top+plate/2).index;
      const source=cells.indexOf(state.id);
      const next=cells.slice();
      if(source>=0){ const occupant=next[target]; next[target]=state.id; next[source]=occupant==null?null:occupant; }
      cells=next; persist(cells);
      state.item.classList.remove('dragging');
      const suppress=function(e){ e.preventDefault(); e.stopImmediatePropagation(); document.removeEventListener('click',suppress,true); };
      document.addEventListener('click',suppress,true);
      clearPointer(); arrange();
      return;
    }
    state.item.classList.remove('dragging');
    clearPointer();
  }
  grid.addEventListener('pointerup',finish);
  grid.addEventListener('pointercancel',()=>finish(null));
  addEventListener('resize',arrange);
  arrange();
  if(typeof MutationObserver!=='undefined'){ const superPage=document.getElementById('superPage'); if(superPage) new MutationObserver(()=>arrange()).observe(superPage,{attributes:true,attributeFilter:['hidden']}); new MutationObserver(()=>arrange()).observe(grid,{childList:true}); }
})();

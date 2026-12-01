(function () {
  'use strict';
  const grid=document.getElementById('superGrid'); if(!grid) return;
  const modeKey='gt30_super_sort_v2', countKey='gt30_super_counts_v2';
  let mode='alphabetical',counts={};
  try { mode=localStorage.getItem(modeKey)==='frequent'?'frequent':'alphabetical';counts=JSON.parse(localStorage.getItem(countKey)||'{}') || {}; } catch (_) {}
  function label(item) { return item.id==='superWeather' ? 'Cuaca' : (item.getAttribute('aria-label') || ''); }
  function arrange() {
    const items=Array.from(grid.children), sorted=items.slice().sort((a,b)=>{
      const ac=Number(counts[a.id])||0,bc=Number(counts[b.id])||0;
      return (mode==='frequent' ? bc-ac : 0) || label(a).localeCompare(label(b),'id',{sensitivity:'base'}) || a.id.localeCompare(b.id);
    });
    if(sorted.some((item,i)=>item!==items[i])) sorted.forEach(item=>grid.appendChild(item));
    sorted.forEach((item,i)=>{item.style.setProperty('--column',i%6);item.style.setProperty('--row-count',Math.min(6,sorted.length-Math.floor(i/6)*6));});
  }
  window.superArrange=arrange;
  function setMode(value) { mode=value;try{localStorage.setItem(modeKey,mode)}catch(_){};arrange();update(); }
  const sort=document.getElementById('superSort');
  function update() {
    if(!sort)return;
    const label=mode==='frequent'?'Urutan favorit berdasarkan frekuensi; ketuk untuk abjad':'Urutan abjad; ketuk untuk favorit berdasarkan frekuensi';
    sort.setAttribute('aria-label',label);sort.title=label;sort.dataset.mode=mode;
  }
  if(sort) sort.addEventListener('click',()=>setMode(mode==='frequent'?'alphabetical':'frequent'));
  update();
  if(grid.addEventListener) grid.addEventListener('click',event=>{
    const item=event.target.closest('#superGrid > *');if(!item || !item.id)return;
    counts[item.id]=Math.min(Number.MAX_SAFE_INTEGER,Math.max(0,Number(counts[item.id])||0)+1);
    try { localStorage.setItem(countKey,JSON.stringify(counts)); } catch (_) {}
    if(mode==='frequent')setTimeout(arrange,0);
  },true);
  arrange(); if(typeof MutationObserver!=='undefined')new MutationObserver(arrange).observe(grid,{childList:true});
})();

(function () {
  'use strict';
  const grid=document.getElementById('superGrid'); if(!grid) return;
  function label(item) { return item.id==='superWeather' ? 'Cuaca' : (item.getAttribute('aria-label') || ''); }
  function arrange() {
    const items=Array.from(grid.children), sorted=items.slice().sort((a,b)=>label(a).localeCompare(label(b),'id',{sensitivity:'base'}) || a.id.localeCompare(b.id));
    if(sorted.some((item,i)=>item!==items[i])) sorted.forEach(item=>grid.appendChild(item));
    sorted.forEach((item,i)=>{item.style.setProperty('--column',i%6);item.style.setProperty('--row-count',Math.min(6,sorted.length-Math.floor(i/6)*6));});
  }
  arrange(); new MutationObserver(arrange).observe(grid,{childList:true});
})();

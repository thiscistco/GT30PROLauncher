(function () {
  'use strict';
  const input=document.getElementById('superSearch'), results=document.getElementById('superSuggestions');
  const grid=document.getElementById('superGrid'), settings=document.getElementById('dockDeviceSettings');
  if(!input || !results || !grid || !settings) return;
  function render() {
    const query=input.value.trim().toLocaleLowerCase(); results.replaceChildren(); results.hidden=!query;
    if(!query) return;
    const entries=Array.from(grid.children).map(el=>({el, label:el.id==='superWeather'?'Cuaca':el.getAttribute('aria-label')}));
    entries.push({el:settings,label:'Setelan'});
    const found=entries.filter(x=>x.label && x.label.toLocaleLowerCase().includes(query));
    for(const item of found) {
      const button=document.createElement('button'); button.type='button'; button.textContent=item.label;
      button.addEventListener('click',()=>{input.value=''; render(); item.el.click();}); results.appendChild(button);
    }
    if(!found.length) { const note=document.createElement('p'); note.textContent='Tidak ada hasil di Super App'; results.appendChild(note); }
  }
  input.addEventListener('input',render);
  settings.addEventListener('click',()=>{input.value='';render();});
  document.getElementById('superBack').addEventListener('click',()=>{input.value='';render();});
  const favorite=document.getElementById('drawerFavorite');
  if(favorite) favorite.addEventListener('click',()=>{const active=favorite.getAttribute('aria-pressed')!=='true';favorite.setAttribute('aria-pressed',String(active));favorite.setAttribute('aria-label','Urutkan favorit dahulu: '+(active?'aktif':'nonaktif'));});
})();

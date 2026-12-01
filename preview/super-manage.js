/* Browser-only shortcut management; installed Android apps cannot be enumerated here. */
(function(){
  'use strict';
  const grid=document.getElementById('superGrid'),empty=document.getElementById('superEmpty'),dialog=document.getElementById('superManageDialog');
  if(!grid || !empty || !dialog)return;
  const key='gt30_super_example_v1';let saved=null,timer=null,pointer=null;
  try{saved=JSON.parse(localStorage.getItem(key)||'null');}catch(_){}
  const add=document.getElementById('superPreviewAdd'),edit=document.getElementById('superPreviewEdit'),remove=document.getElementById('superPreviewDelete'),box=document.getElementById('superPreviewEditBox'),input=document.getElementById('superPreviewName'),status=document.getElementById('superManageStatus');
  function persist(){try{if(saved)localStorage.setItem(key,JSON.stringify(saved));else localStorage.removeItem(key);}catch(_){}}
  function render(){
    let item=document.getElementById('superExampleShortcut');
    if(!saved){if(item)item.remove();}
    else {if(!item){item=document.createElement('button');item.id='superExampleShortcut';item.type='button';item.className='super-icon-button';const img=document.createElement('img');img.src='assets/notes-grid.svg';img.alt='';img.setAttribute('aria-hidden','true');item.appendChild(img);item.addEventListener('click',()=>{status.textContent='Ini hanya contoh preview; aplikasi perangkat tidak dibuka.';dialog.showModal();});grid.appendChild(item);}item.setAttribute('aria-label',saved.name || 'Aplikasi contoh');item.title=(saved.name || 'Aplikasi contoh')+' · simulasi';}
    add.disabled=!!saved;edit.disabled=!saved;remove.disabled=!saved;box.hidden=true;
    if(window.superArrange)window.superArrange();
  }
  function show(){status.textContent='';box.hidden=true;dialog.showModal();}
  function cancel(){if(timer!==null)clearTimeout(timer);timer=null;pointer=null;}
  empty.addEventListener('pointerdown',e=>{if(e.button!==0 || e.isPrimary===false)return;cancel();pointer={id:e.pointerId,x:e.clientX,y:e.clientY};timer=setTimeout(()=>{if(!pointer)return;timer=null;pointer=null;document.dispatchEvent(new Event('pointercancel'));show();},500);});
  document.addEventListener('pointermove',e=>{if(pointer && e.pointerId===pointer.id && Math.hypot(e.clientX-pointer.x,e.clientY-pointer.y)>10)cancel();});
  document.addEventListener('pointerup',cancel);document.addEventListener('pointercancel',cancel);
  empty.addEventListener('keydown',e=>{if(e.key==='Enter' || e.key===' '){e.preventDefault();show();}});
  add.addEventListener('click',()=>{saved={name:'Aplikasi contoh'};persist();render();status.textContent='Pintasan contoh ditambahkan di preview.';});
  edit.addEventListener('click',()=>{if(!saved)return;box.hidden=false;input.value=saved.name;input.focus();input.select();});
  document.getElementById('superPreviewSave').addEventListener('click',()=>{if(!saved)return;saved.name=input.value.trim() || 'Aplikasi contoh';persist();render();status.textContent='Nama pintasan contoh disimpan.';});
  remove.addEventListener('click',()=>{saved=null;persist();render();status.textContent='Pintasan contoh dihapus; tidak ada aplikasi perangkat yang dihapus.';});
  document.querySelectorAll('#superManageDialog [data-close-dialog],#superSortDialog [data-close-dialog]').forEach(b=>b.addEventListener('click',()=>b.closest('dialog').close()));
  render();
})();

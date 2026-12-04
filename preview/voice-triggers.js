/* Preview implementation of button-initiated trigger modes; never starts audio. */
(function(){
 'use strict';
 var defaults={enabled:false,command:'yo',typing:'ketik',chat:'robot'}, key='gt30-voice-triggers-v1';
 function clean(v){v=String(v||'').trim().replace(/\s+/g,' ');if(!v || v.length>48 || !/^[\p{L}\p{N} ]+$/u.test(v))throw Error('Gunakan 1–48 huruf, angka, dan spasi.');return v.toLocaleLowerCase('id');}
 function normalized(config){var c={enabled:!!config.enabled,command:clean(config.command),typing:clean(config.typing),chat:clean(config.chat)},a=[c.command,c.typing,c.chat];for(var i=0;i<a.length;i++)for(var j=i+1;j<a.length;j++)if(a[i]===a[j]||a[i].startsWith(a[j]+' ')||a[j].startsWith(a[i]+' '))throw Error('Kata pemicu tidak boleh sama atau saling mengawali.');return c;}
 function load(){try{return normalized(Object.assign({},defaults,JSON.parse(localStorage.getItem(key)||'{}')));}catch(e){return Object.assign({},defaults);}}
 function save(v){var c=normalized(v);localStorage.setItem(key,JSON.stringify(c));return c;}
 function session(config){var c=normalized(config),mode='',text='',last=0;
  function accept(s,now){s=String(s||'').trim();if(!s)return '';if(mode && (now<last || now-last>30000)){mode='';text='';}
   if(mode){last=now;text+=(text?' ':'')+s;return '';}
   for(var name of ['command','typing','chat']){var re=new RegExp('^\\s*'+c[name].split(' ').map(function(x){return x.replace(/[.*+?^${}()|[\]\\]/g,'\\$&');}).join('\\s+')+'(?=$|[\\s,:.!?])(?:[\\s,:.!?]+|$)','iu'),m=re.exec(s);
    if(m){mode=name;last=now;text=s.slice(m[0].length).trim();return name;}}
   return '';
  }
  return {accept:accept,mode:function(){return mode;},content:function(){return text;}};
 }
 window.previewVoiceTriggers={load:load,save:save,session:session};
 var enabled=document.getElementById('settingsVoiceTrigger'), fields=['Command','Typing','Chat'].map(function(n){return document.getElementById('settingsTrigger'+n);}), saveButton=document.getElementById('settingsTriggerSave'),info=document.getElementById('settingsTriggerInfo');
 if(!enabled || fields.some(function(x){return !x;}) || !saveButton || !info)return;
 var dialog=document.getElementById('settingsTriggerDialog'),open=document.getElementById('settingsTriggerOpen'),cancel=document.getElementById('settingsTriggerCancel');
 if(open && dialog)open.addEventListener('click',function(){var config=load();fields[0].value=config.command;fields[1].value=config.typing;fields[2].value=config.chat;info.textContent='';dialog.showModal();});
 if(cancel && dialog)cancel.addEventListener('click',function(){dialog.close();});
 var c=load();enabled.checked=c.enabled;fields[0].value=c.command;fields[1].value=c.typing;fields[2].value=c.chat;
 enabled.addEventListener('change',function(){try{var current=load();current.enabled=enabled.checked;save(current);info.textContent='Pilihan disimpan di browser.';}catch(e){enabled.checked=!enabled.checked;info.textContent='Pilihan tidak dapat disimpan.';}});
 saveButton.addEventListener('click',function(){try{save({enabled:enabled.checked,command:fields[0].value,typing:fields[1].value,chat:fields[2].value});info.textContent='Kata pemicu disimpan di browser. Chat lokal belum tersedia di preview.';if(dialog && dialog.open)dialog.close();}catch(e){info.textContent=e.message;}});
})();

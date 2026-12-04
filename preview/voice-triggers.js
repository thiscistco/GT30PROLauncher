/* Preview implementation of button-initiated command triggers; never starts audio. */
(function(){
 'use strict';
 var defaults={enabled:false,command:'yo'}, key='gt30-voice-triggers-v1';
 function clean(v){v=String(v||'').trim().replace(/\s+/g,' ');if(!v || v.length>48 || !/^[\p{L}\p{N} ]+$/u.test(v))throw Error('Gunakan 1–48 huruf, angka, dan spasi.');return v.toLocaleLowerCase('id');}
 function normalized(config){return {enabled:!!config.enabled,command:clean(config.command)};}
 function load(){try{return normalized(Object.assign({},defaults,JSON.parse(localStorage.getItem(key)||'{}')));}catch(e){return Object.assign({},defaults);}}
 function save(v){var c=normalized(v);localStorage.setItem(key,JSON.stringify(c));return c;}
 function session(config){var c=normalized(config),mode='',text='',last=0;
  function accept(s,now){s=String(s||'').trim();if(!s)return '';if(mode && (now<last || now-last>30000)){mode='';text='';}
   if(mode){last=now;text+=(text?' ':'')+s;return '';}
   var re=new RegExp('^\\s*'+c.command.split(' ').map(function(x){return x.replace(/[.*+?^${}()|[\]\\]/g,'\\$&');}).join('\\s+')+'(?=$|[\\s,:.!?])(?:[\\s,:.!?]+|$)','iu'),m=re.exec(s);
   if(m){mode='command';last=now;text=s.slice(m[0].length).trim();return 'command';}
   return '';
  }
  return {accept:accept,mode:function(){return mode;},content:function(){return text;}};
 }
 window.previewVoiceTriggers={load:load,save:save,session:session};
 var enabled=document.getElementById('settingsVoiceTrigger'), field=document.getElementById('settingsTriggerCommand'), saveButton=document.getElementById('settingsTriggerSave'),info=document.getElementById('settingsTriggerInfo');
 if(!enabled || !field || !saveButton || !info)return;
 var dialog=document.getElementById('settingsTriggerDialog'),open=document.getElementById('settingsTriggerOpen'),cancel=document.getElementById('settingsTriggerCancel');
 if(open && dialog)open.addEventListener('click',function(){var config=load();field.value=config.command;info.textContent='';dialog.showModal();});
 if(cancel && dialog)cancel.addEventListener('click',function(){dialog.close();});
 var c=load();enabled.checked=c.enabled;field.value=c.command;
 enabled.addEventListener('change',function(){try{var current=load();current.enabled=enabled.checked;save(current);info.textContent='Pilihan disimpan di browser.';}catch(e){enabled.checked=!enabled.checked;info.textContent='Pilihan tidak dapat disimpan.';}});
 saveButton.addEventListener('click',function(){try{save({enabled:enabled.checked,command:field.value});info.textContent='Kata pemicu disimpan di browser.';if(dialog && dialog.open)dialog.close();}catch(e){info.textContent=e.message;}});
})();

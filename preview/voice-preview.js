/* Browser-only speech preview. Recognition may use a browser-provided service. */
(function () {
  'use strict';
  var home=document.getElementById('homeVoice'), fab=document.getElementById('appVoiceFab');
  var panel=document.getElementById('voiceReview'), box=document.getElementById('voiceTranscript');
  var status=document.getElementById('voicePreviewStatus'), screen=document.querySelector('.screen');
  if(!home || !fab || !panel || !box || !status || !screen) return;
  var active=false, control=null, textAnimation=null, panelAnimation=null, recognition=null, listening=false, finalText='', partialText='', session=0, sharedOpen=false;
  var meterStream=null, meterContext=null, meterFrame=0, meterToken=0;
  var pendingTarget=null, target=null, targetInvalid=false;
  var bars=Array.prototype.slice.call(panel.querySelectorAll('.voice-review-wave i'));
  function resetWave(){bars.forEach(function(bar){bar.style.transform='';});}
  function stopMeter(){
    meterToken++; if(meterFrame)cancelAnimationFrame(meterFrame);meterFrame=0;
    if(meterStream){meterStream.getTracks().forEach(function(t){t.stop();});meterStream=null;}
    if(meterContext){var ctx=meterContext;meterContext=null;try{var result=ctx.close();if(result && result.catch)result.catch(function(){});}catch(e){}}
    resetWave();
  }
  function startMeter(current){
    if(!motionAllowed() || !navigator.mediaDevices || !navigator.mediaDevices.getUserMedia || !(window.AudioContext || window.webkitAudioContext)) return;
    var token=++meterToken;
    navigator.mediaDevices.getUserMedia({audio:true}).then(function(stream){
      if(!active || current!==session || token!==meterToken){stream.getTracks().forEach(function(t){t.stop();});return;}
      meterStream=stream;
      try {
        var ctx=new (window.AudioContext || window.webkitAudioContext)(); meterContext=ctx;
        if(ctx.resume){var resumed=ctx.resume();if(resumed && resumed.catch)resumed.catch(function(){});}
        var analyser=ctx.createAnalyser();analyser.fftSize=256;ctx.createMediaStreamSource(stream).connect(analyser);
        var data=new Float32Array(analyser.fftSize);
        function tick(){
          if(!active || current!==session || token!==meterToken)return;
          if(window.matchMedia('(prefers-reduced-motion: reduce)').matches){resetWave();stopMeter();return;}
          analyser.getFloatTimeDomainData(data);var sum=0;for(var i=0;i<data.length;i++)sum+=data[i]*data[i];
          var level=Math.sqrt(sum/data.length);
          if(level<.018)resetWave();else {var strength=Math.min(1,(level-.018)*8);bars.forEach(function(bar,i){bar.style.transform='scaleY('+(0.72+strength*(.20+.08*(i%3)))+')';});}
          meterFrame=requestAnimationFrame(tick);
        }
        tick();
      }catch(e){stopMeter();}
    }).catch(function(){ /* Recognition can still work without a separate local level meter. */ });
  }
  function motionAllowed(){return !!(window.matchMedia && !window.matchMedia('(prefers-reduced-motion: reduce)').matches && box.animate);}
  function cancel(a){if(a)a.cancel();}
  function resizeText(){box.style.height='0px'; var max=Math.max(control ? control.offsetHeight : 38,screen.clientHeight-(parseFloat(box.style.bottom)||0)-8);box.style.height=Math.min(max,Math.max(box.scrollHeight,control ? control.offsetHeight : 38))+'px';box.style.overflowY=box.scrollHeight>max?'auto':'hidden';}
  function position(){
    if(!active || !control) return;
    var s=screen.getBoundingClientRect(), f=control.getBoundingClientRect();
    // Rectangles are in viewport pixels; offsets below are local CSS pixels.
    // Account for the preview's CSS zoom without changing physical calibration.
    var scale=screen.offsetWidth ? s.width/screen.offsetWidth : 1;
    if(!scale) scale=1;
    var bottom=(s.bottom-f.bottom)/scale, center=(s.right-f.right+f.width/2)/scale;
    var right=sharedOpen ? center : center+panel.offsetWidth/2+8;
    // For centered home control or a very narrow screen, preserve a usable box
    // instead of letting a symmetric margin consume its entire width.
    var left=Math.max(0,Math.min((s.right-f.right)/scale,Math.max(0,s.width/scale-right-38)));
    panel.style.right=(center-panel.offsetWidth/2)+'px'; panel.style.bottom=(bottom-4)+'px';
    box.style.left=left+'px'; box.style.right=right+'px'; box.style.bottom=bottom+'px'; resizeText();
  }
  function startRecognition(){
    var Recognition=window.SpeechRecognition || window.webkitSpeechRecognition;
    if(!window.isSecureContext || !Recognition){status.textContent='Pengenalan suara tidak tersedia: gunakan browser yang mendukung di koneksi aman (HTTPS). Anda dapat mengetik teks untuk simulasi.';return;}
    var current=++session, r;
    try {r=new Recognition(); recognition=r; r.lang='id-ID'; r.continuous=true; r.interimResults=true; listening=true;
      r.onresult=function(event){if(!active || current!==session)return; var partial='';for(var i=event.resultIndex;i<event.results.length;i++){var result=event.results[i];if(result.isFinal)finalText+=(finalText?' ':'')+result[0].transcript.trim();else partial+=result[0].transcript;}partialText=partial;box.value=[finalText,partialText].filter(Boolean).join(' ');resizeText();};
      r.onerror=function(event){if(current!==session)return;stopMeter();listening=false;partialText='';box.value=finalText;resizeText();recognition=null;session++;status.textContent='Mikrofon/pengenalan gagal ('+(event.error || 'tidak diketahui')+'). Anda dapat mengetik untuk simulasi.';};
      r.onend=function(){if(current!==session)return;stopMeter();listening=false;if(partialText){partialText='';box.value=finalText;resizeText();}recognition=null; if(active)status.textContent='Pengenalan berhenti. Periksa teks lalu tekan centang; X membatalkan.';};
      r.start();startMeter(current);
      status.textContent='Browser meminta izin mikrofon. Suara dapat dikirim ke layanan pengenalan browser. Periksa teks dan tekan centang; hanya simulasi preview.';
    } catch(e){recognition=null;listening=false;status.textContent='Mikrofon tidak dapat dimulai. Anda dapat mengetik untuk simulasi.';}
  }
  function show(which){
    if(active) return;
    var useShared=which===fab && (!document.getElementById('superPage').hidden || !document.getElementById('drawerPage').hidden) && ['clockPage','calendarPage','weatherPage','timetablePage','notesPage','systemPanelPreview'].every(function(id){return document.getElementById(id).hidden;});
    var oldText=!box.hidden && textAnimation ? getComputedStyle(box) : null, oldPanel=!panel.hidden && panelAnimation ? getComputedStyle(panel) : null;
    var ts=oldText?oldText.transform:null, to=oldText?oldText.opacity:null, ps=oldPanel?oldPanel.transform:null, po=oldPanel?oldPanel.opacity:null;
    cancel(textAnimation);cancel(panelAnimation);textAnimation=panelAnimation=null; active=true; control=which; sharedOpen=useShared;finalText=partialText=''; panel.hidden=false;panel.removeAttribute('aria-hidden');panel.inert=false;box.hidden=false;box.removeAttribute('aria-hidden');box.style.pointerEvents='';screen.classList.add('voice-control-open');screen.classList.toggle('shared-voice-open',sharedOpen);box.placeholder=sharedOpen?'Berikan Perintah':'berikan perintah';
    target=pendingTarget; pendingTarget=null; targetInvalid=false;
    which.setAttribute('aria-expanded','true');position();
    var offset=Math.max(0,panel.offsetHeight-control.offsetHeight-8);
    if(!ts)ts=sharedOpen?'translateY('+offset+'px)':'scaleX(0)';if(to==null)to=sharedOpen?1:0;
    if(!ps)ps=sharedOpen?'translateY('+offset+'px)':'scaleY(.2)';if(po==null)po=sharedOpen?1:0;
    if(motionAllowed()) {textAnimation=box.animate([{transform:ts,opacity:to},{transform:sharedOpen?'translateY(0)':'scaleX(1)',opacity:1}],{duration:320,easing:'cubic-bezier(.2,0,0,1)'});panelAnimation=panel.animate([{transform:ps,opacity:po},{transform:sharedOpen?'translateY(0)':'scaleY(1)',opacity:1}],{duration:320,easing:'cubic-bezier(.2,0,0,1)'});}
    startRecognition();
  }
  function stopRecognition(){session++;stopMeter();listening=false;partialText='';var r=recognition;recognition=null;if(r){try{r.abort();}catch(e){}}}
  function close(restore,message){
    if(!active)return;var previous=control, wasShared=sharedOpen; active=false; stopRecognition();box.value='';box.setAttribute('aria-hidden','true');box.style.pointerEvents='none';panel.setAttribute('aria-hidden','true');panel.inert=true;
    if(!wasShared)screen.classList.remove('voice-control-open');
    var tc=getComputedStyle(box), pc=getComputedStyle(panel), ts=tc.transform==='none'?(wasShared?'translateY(0)':'scaleX(1)'):tc.transform, ps=pc.transform==='none'?(wasShared?'translateY(0)':'scaleY(1)'):pc.transform, to=tc.opacity, po=pc.opacity;
    var offset=Math.max(0,panel.offsetHeight-previous.offsetHeight-8);
    cancel(textAnimation);cancel(panelAnimation);textAnimation=panelAnimation=null;
    if(motionAllowed() && restore){
      textAnimation=box.animate([{transform:ts,opacity:to},{transform:wasShared?'translateY('+offset+'px)':'scaleX(0)',opacity:wasShared?1:0}],{duration:320,easing:'cubic-bezier(1,0,.8,1)',fill:'forwards'});
      panelAnimation=panel.animate([{transform:ps,opacity:po},{transform:wasShared?'translateY('+offset+'px)':'scaleY(.2)',opacity:wasShared?1:0}],{duration:320,easing:'cubic-bezier(1,0,.8,1)',fill:'forwards'});
      var ta=textAnimation,pa=panelAnimation;ta.onfinish=function(){if(!active)box.hidden=true;if(textAnimation===ta)textAnimation=null;ta.cancel();};pa.onfinish=function(){if(!active){panel.hidden=true;if(wasShared){screen.classList.remove('voice-control-open');screen.classList.remove('shared-voice-open');}}if(panelAnimation===pa)panelAnimation=null;pa.cancel();};
    } else {box.hidden=true;panel.hidden=true;if(wasShared){screen.classList.remove('voice-control-open');screen.classList.remove('shared-voice-open');}}
    if(previous){previous.setAttribute('aria-expanded','false');if(restore && !previous.hidden)previous.focus();}
    status.textContent=message || 'Simulasi suara selesai; tidak ada perintah yang dijalankan.';control=null; target=null; targetInvalid=false;
  }
  function approve(){
    if(listening && partialText){status.textContent='Tunggu hasil akhir pengenalan sebelum menekan centang.';return;}
    var text=box.value.trim();
    if(target) {
      var el=target.el;
      if(targetInvalid || !el.isConnected || !el.getClientRects().length || el.disabled || el.readOnly || el.type==='password' || el.value!==target.value) {status.textContent='Kolom teks tidak lagi aktif. Batalkan dan coba lagi.';return;}
      var start=target.start,end=target.end, value=text;
      el.setRangeText(value,start,end,'end'); el.dispatchEvent(new Event('input',{bubbles:true}));
      close(false,'Teks dimasukkan ke kolom preview.'); el.focus(); return;
    }
    var match=/^(yo|ketik|type|input|masukkan)(?:\s+|[:,]\s*|$)(.*)$/i.exec(text);
    var actions={'super app':'tabSuper','beranda':'tabHome','home':'tabHome','homescreen':'tabHome','jam':'openClockModule','jam dunia':'openClockModule','kalender':'openCalendarModule','catatan':'openNotesModule','jadwal mengajar':'openTimetableModule'};
    if(!match || !match[2].trim()){status.textContent='Gunakan yo untuk navigasi, atau ketik, type, input, masukkan untuk teks.';return;}
    if(match[1].toLowerCase()!=='yo'){close(true,'Teks disetujui untuk simulasi saja; tidak dikirim ke aplikasi Android.');return;}
    var command=match[2].toLowerCase().trim().replace(/[.!?]+$/,'').replace(/^buka\s+/,'');var id=actions[command];
    if(!id){status.textContent='Perintah belum didukung dalam preview; tidak ada tindakan dijalankan.';return;}
    close(true,'Perintah navigasi dijalankan hanya di preview.');
    if(id.startsWith('open'))document.getElementById('tabSuper').click();
    document.getElementById(id).click();
  }
  function register(button){var held=false,down=false,suppressClick=false,timer;
    button.setAttribute('aria-expanded','false');button.addEventListener('pointerdown',function(e){if(e.button!==0)return;var el=document.activeElement; pendingTarget=el && el!==box && (el instanceof HTMLTextAreaElement || el instanceof HTMLInputElement && ['text','search','email','url','tel'].includes(el.type)) && !el.disabled && !el.readOnly && el.selectionStart!=null ? {el:el,start:el.selectionStart,end:el.selectionEnd,value:el.value} : null;down=true;held=false;suppressClick=false;if(button.setPointerCapture)button.setPointerCapture(e.pointerId);timer=setTimeout(function(){if(!down)return;held=true;show(button);},500);});
    function release(e){if(!down)return;down=false;clearTimeout(timer);if(held){suppressClick=true;if(e.type==='pointercancel')close(false);else if(recognition){stopMeter();try{recognition.stop();}catch(err){}}}if(e.type==='pointercancel')suppressClick=true;}
    button.addEventListener('pointerup',release);button.addEventListener('pointercancel',release);button.addEventListener('click',function(){if(suppressClick){suppressClick=false;return;}show(button);});
  }
  register(home);register(fab);document.getElementById('voiceApprove').addEventListener('click',approve);document.getElementById('voiceCancel').addEventListener('click',function(){close(true);});
  document.addEventListener('focusin',function(e){if(active && target && e.target!==target.el && e.target!==box && e.target!==document.getElementById('voiceApprove') && e.target!==document.getElementById('voiceCancel') && e.target!==control) targetInvalid=true;});
  box.addEventListener('input',function(){finalText=box.value;partialText='';resizeText();});window.addEventListener('resize',position);
  var pages=['drawerPage','superPage','clockPage','calendarPage','weatherPage','timetablePage','notesPage','pathDraw'].map(function(id){return document.getElementById(id);}).filter(Boolean);
  function update(){home.hidden=pages.some(function(page){return !page.hidden;});if(active)close(false);else if(panelAnimation && sharedOpen){cancel(textAnimation);cancel(panelAnimation);textAnimation=panelAnimation=null;box.hidden=true;panel.hidden=true;screen.classList.remove('voice-control-open');screen.classList.remove('shared-voice-open');sharedOpen=false;}}
  update();if(typeof MutationObserver!=='undefined'){var observer=new MutationObserver(update);pages.forEach(function(page){observer.observe(page,{attributes:true,attributeFilter:['hidden']});});}
})();

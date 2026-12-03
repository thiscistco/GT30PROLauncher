/* Browser-only speech preview. Recognition may use a browser-provided service. */
(function () {
  'use strict';
  var home=document.getElementById('homeVoice'), fab=document.getElementById('appVoiceFab');
  var panel=document.getElementById('voiceReview'), box=document.getElementById('voiceTranscript'), robot=document.getElementById('voiceRobot'), robotWrap=document.getElementById('voiceRobotWrap');
  var status=document.getElementById('voicePreviewStatus'), screen=document.querySelector('.screen');
  var robotEntrance=robotWrap&&robotWrap.querySelector('.voice-robot-entrance'), robotShadow=robotWrap&&robotWrap.querySelector('.voice-robot-shadow');
  var robotEntranceAnimation=null, robotShadowAnimation=null;
  if(!home || !fab || !panel || !box || !robot || !robotWrap || !status || !screen) return;
  var mainScreen=screen, farmScreen=document.getElementById('farmPhoneScreen');
  var active=false, control=null, textAnimation=null, panelAnimation=null, yesAnimation=null, waveAnimation=null, recognition=null, listening=false, finalText='', partialText='', session=0, sharedOpen=false;
  var meterStream=null, meterContext=null, meterFrame=0, meterToken=0;
  var pendingTarget=null, target=null, targetInvalid=false, triggerSession=null;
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
  function hideMascot(){
    cancel(robotEntranceAnimation);cancel(robotShadowAnimation);robotEntranceAnimation=robotShadowAnimation=null;
    robotWrap.classList.remove('entering');robotWrap.hidden=true;
  }
  function showMascot(){
    if(!active)return;
    cancel(robotEntranceAnimation);cancel(robotShadowAnimation);robotEntranceAnimation=robotShadowAnimation=null;
    robotWrap.hidden=false;
    if(!motionAllowed() || !robotEntrance || !robotShadow)return;
    // The stationary wrapper clips the head to the area outside the text.
    // For the top-edge fallback the movement is mirrored, away from the panel.
    var h=robotWrap.offsetHeight,sign=robotWrap.dataset.side==='below'?-1:1,bounce=Math.min(6,h*.05);
    if(!h)return;
    robotWrap.classList.add('entering');
    var anim=robotEntrance.animate([
      {transform:'translateY('+(sign*h)+'px)',easing:'cubic-bezier(.22,1,.36,1)'},
      {transform:'translateY('+(-sign*bounce)+'px)',offset:.72,easing:'ease-in-out'},
      {transform:'translateY(0)'}
    ],{duration:480,fill:'both'});
    robotEntranceAnimation=anim;
    robotShadowAnimation=robotShadow.animate([{opacity:0},{opacity:1}],{duration:350,fill:'both'});
    anim.onfinish=function(){if(robotEntranceAnimation===anim){robotEntranceAnimation=null;anim.cancel();cancel(robotShadowAnimation);robotShadowAnimation=null;robotWrap.classList.remove('entering');}};
  }
  if(window.matchMedia) {
    var reducedMotion=window.matchMedia('(prefers-reduced-motion: reduce)');
    var reduceChanged=function(e){if(e.matches){cancel(robotEntranceAnimation);cancel(robotShadowAnimation);robotEntranceAnimation=robotShadowAnimation=null;robotWrap.classList.remove('entering');}};
    if(reducedMotion.addEventListener)reducedMotion.addEventListener('change',reduceChanged);
    else if(reducedMotion.addListener)reducedMotion.addListener(reduceChanged);
  }
  // The text field surrounds the panel vertically and its outer side shares
  // the panel edge. Long results scroll without moving the controls.
  function updateRobotExpression(){
    // Temporary keyword-based display only, not an AI understanding of emotion.
    var text=box.value.toLocaleLowerCase('id'), sad=/(^|[^\p{L}])(sedih|berduka|meninggal|kehilangan|duka|berkabung)(?=$|[^\p{L}])/u;
    var happy=/(^|[^\p{L}])(senang|gembira|bahagia|selamat|terima kasih|hore)(?=$|[^\p{L}])/u;
    var expression=sad.test(text)?'sad':happy.test(text)?'happy':text.includes('?')?'thinking':'neutral';
    if(robot.dataset.expression!==expression){robot.dataset.expression=expression;robot.src='assets/voice-robot'+(expression==='neutral'?'':'-'+expression)+'.png';}
  }
  function resizeText(){ box.style.overflowY=box.scrollHeight>box.clientHeight?'auto':'hidden';updateRobotExpression(); }
  function position(){
    if(!active || !control) return;
    var s=screen.getBoundingClientRect(),f=control.getBoundingClientRect(),scale=screen.offsetWidth?s.width/screen.offsetWidth:1;if(!scale)scale=1;
    var x=(f.left-s.left)/scale,y=(f.top-s.top)/scale,size=f.width/scale,w=screen.clientWidth,h=screen.clientHeight;
    // Use fractional layout bounds, not rounded offset sizes, to keep the
    // cross and voice button concentric at every size and preview zoom.
    var panelBounds=panel.getBoundingClientRect(),panelHeight=panelBounds.height/scale,panelWidth=panelBounds.width/scale;
    var down=y<panelHeight-size && h-y>=panelHeight;
    panel.dataset.direction=down?'down':'up';panel.style.flexDirection=down?'column-reverse':'column';
    var left=Math.max(0,Math.min(w-panelWidth,x+(size-panelWidth)/2));
    var pad=(panelWidth-size)/2;var top=Math.max(0,Math.min(h-panelHeight,down?y-pad:y+size-panelHeight+pad));
    panel.style.left=left+'px';panel.style.top=top+'px';panel.style.right='auto';panel.style.bottom='auto';
    var start,end,minWidth=panelWidth+12+48;
    var textOnRight=x+size/2<w/2, center=left+panelWidth/2;
    // Equal outer margins unless a screen edge forces both to shrink.
    var outer=Math.max(0,Math.min(8,textOnRight?left:w-left-panelWidth,down?h-top-panelHeight:top));
    if(textOnRight){start=left-outer;end=Math.min(w,Math.max(w-(x+size),start+minWidth));}
    else {end=left+panelWidth+outer;start=Math.max(0,Math.min(w-(x+size),end-minWidth));}
    var innerPad=(panelWidth+outer+12)+'px';
    box.style.paddingLeft=textOnRight?innerPad:'12px';box.style.paddingRight=textOnRight?'12px':innerPad;
    box.style.transformOrigin=(center-start)+'px center';
    box.dataset.side=textOnRight?'right':'left';
    var textTop=Math.max(0,top-outer),textBottom=Math.min(h,top+panelHeight+outer);
    box.style.left=start+'px';box.style.width=Math.max(1,end-start)+'px';box.style.top=textTop+'px';box.style.height=(textBottom-textTop)+'px';box.style.right='auto';box.style.bottom='auto';
    // Larger floating head, always outside the text panel. Prefer above;
    // use the lower side when the top edge does not have enough room.
    var wantedWidth=Math.min(180,w), wantedHeight=wantedWidth*391/480, robotGap=8;
    var spaceAbove=Math.max(0,textTop-robotGap), spaceBelow=Math.max(0,h-textBottom-robotGap);
    var below=spaceAbove<wantedHeight && spaceBelow>spaceAbove;
    var robotHeight=Math.min(wantedHeight,below?spaceBelow:spaceAbove);
    var robotWidth=robotHeight*480/391;
    var robotLeft=Math.max(0,Math.min(w-robotWidth,(start+end-robotWidth)/2));
    var robotTop=below?textBottom+robotGap:textTop-robotGap-robotHeight;
    robotWrap.dataset.side=below?'below':'above';robotWrap.style.left=robotLeft+'px';robotWrap.style.top=robotTop+'px';robotWrap.style.width=robotWidth+'px';robotWrap.style.height=robotHeight+'px';resizeText();
  }
  function startRecognition(){
    var Recognition=window.SpeechRecognition || window.webkitSpeechRecognition;
    if(!window.isSecureContext || !Recognition){status.textContent='Pengenalan suara tidak tersedia: gunakan browser yang mendukung di koneksi aman (HTTPS). Anda dapat mengetik teks untuk simulasi.';return;}
    var current=++session, r;
    try {r=new Recognition(); recognition=r; r.lang='id-ID'; r.continuous=true; r.interimResults=true; listening=true;
      r.onresult=function(event){if(!active || current!==session)return; var partial='';for(var i=event.resultIndex;i<event.results.length;i++){var result=event.results[i];if(result.isFinal){var segment=result[0].transcript.trim();finalText+=(finalText?' ':'')+segment;if(triggerSession){var activated=triggerSession.accept(segment,performance.now());if(activated)status.textContent=activated==='chat'?'Chatbot belum tersedia.':(activated==='command'?'Mode perintah':'Mode dikte')+' aktif. Ucapkan isi lalu tekan centang.';}}else partial+=result[0].transcript;}partialText=partial;box.value=[finalText,partialText].filter(Boolean).join(' ');resizeText();};
      r.onerror=function(event){if(current!==session)return;stopMeter();listening=false;partialText='';box.value=finalText;resizeText();recognition=null;session++;status.textContent='Mikrofon/pengenalan gagal ('+(event.error || 'tidak diketahui')+'). Anda dapat mengetik untuk simulasi.';};
      r.onend=function(){if(current!==session)return;stopMeter();listening=false;if(partialText){partialText='';box.value=finalText;resizeText();}recognition=null; if(active)status.textContent='Pengenalan berhenti. Periksa teks lalu tekan centang; X membatalkan.';};
      r.start();startMeter(current);
      status.textContent='Browser meminta izin mikrofon. Suara dapat dikirim ke layanan pengenalan browser. Periksa teks dan tekan centang; hanya simulasi preview.';
    } catch(e){recognition=null;listening=false;status.textContent='Mikrofon tidak dapat dimulai. Anda dapat mengetik untuk simulasi.';}
  }
  var yes=document.getElementById('voiceApprove'),wave=panel.querySelector('.voice-review-wave');
  function stopAnimations(){cancel(textAnimation);cancel(panelAnimation);cancel(yesAnimation);cancel(waveAnimation);textAnimation=panelAnimation=yesAnimation=waveAnimation=null;}
  function animatePanel(show,restore){
    var down=panel.dataset.direction==='down',step=(control?parseFloat(getComputedStyle(control).height):parseFloat(getComputedStyle(fab).width)||76)+5, sign=down?-1:1;
    var yesNow=getComputedStyle(yes).transform,waveNow=getComputedStyle(wave).transform,clipNow=getComputedStyle(panel).clipPath;
    var waveOpacity=getComputedStyle(wave).opacity, textNow=getComputedStyle(box).transform;
    // Preserve an interrupted opening while the text collapses first.
    yes.style.transform=yesNow;wave.style.transform=waveNow;wave.style.opacity=waveOpacity;panel.style.clipPath=clipNow;
    stopAnimations();
    function done(){if(!active){stopAnimations();panel.hidden=true;box.hidden=true;screen.classList.remove('voice-control-open','shared-voice-open');panel.classList.remove('text-surface-open');yes.style.transform='';wave.style.transform='';wave.style.opacity='';panel.style.clipPath='';}}
    if(!motionAllowed() || !restore){if(show){box.style.pointerEvents='';panel.classList.add('text-surface-open');showMascot();}else done();return;}
    if(!show && !box.hidden) {
      panel.classList.remove('text-surface-open');
      textAnimation=box.animate([{transform:textNow==='none'?'scaleX(1)':textNow},{transform:'scaleX(0)'}],{duration:220,easing:'cubic-bezier(1,0,.8,1)',fill:'forwards'});
      var closing=textAnimation;closing.onfinish=function(){if(textAnimation===closing && !active){box.hidden=true;textAnimation=null;closing.cancel();animatePanel(false,true);}};
      return;
    }
    var fromY=yesNow==='none'?(show?'translateY('+(sign*2*step)+'px)':'translateY(0)'):yesNow;
    var fromWave=waveNow==='none'?(show?'translateY('+(sign*step)+'px)':'translateY(0)'):waveNow;
    var closed=down?'inset(0 0 calc(100% - '+(step+3)+'px) 0 round 100px)':'inset(calc(100% - '+(step+3)+'px) 0 0 0 round 100px)';
    var fromClip=clipNow==='none'?(show?closed:'inset(0 round 100px)'):clipNow;
    if(show) {
      panel.classList.remove('text-surface-open');box.style.pointerEvents='none';
      textAnimation=box.animate([{transform:'scaleX(0)'},{transform:'scaleX(1)'}],{delay:320,duration:320,easing:'cubic-bezier(.2,0,0,1)',fill:'both'});
      var ta=textAnimation;ta.onfinish=function(){if(textAnimation===ta){textAnimation=null;ta.cancel();if(active){box.style.pointerEvents='';panel.classList.add('text-surface-open');showMascot();}}};
    }
    var opt={duration:320,easing:show?'cubic-bezier(.2,0,0,1)':'cubic-bezier(1,0,.8,1)',fill:'forwards'};
    yesAnimation=yes.animate([{transform:fromY},{transform:show?'translateY(0)':'translateY('+(sign*2*step)+'px)'}],opt);
    waveAnimation=wave.animate([{transform:fromWave,opacity:show?0:1},{transform:show?'translateY(0)':'translateY('+(sign*step)+'px)',opacity:show?1:0}],opt);
    panelAnimation=panel.animate([{clipPath:fromClip},{clipPath:show?'inset(0 round 100px)':closed}],opt);
    var pa=panelAnimation;pa.onfinish=function(){if(panelAnimation===pa){if(!show)done();else {cancel(panelAnimation);cancel(yesAnimation);cancel(waveAnimation);panelAnimation=yesAnimation=waveAnimation=null;yes.style.transform='';wave.style.transform='';wave.style.opacity='';panel.style.clipPath='';}}};
  }
  function show(which){
    if(active)return;
    stopAnimations();hideMascot();active=true;control=which;sharedOpen=which===fab;finalText=partialText='';
    panel.hidden=false;panel.removeAttribute('aria-hidden');panel.inert=false;box.hidden=false;box.removeAttribute('aria-hidden');box.style.pointerEvents='';
    screen.classList.add('voice-control-open');screen.classList.toggle('shared-voice-open',sharedOpen);box.placeholder=sharedOpen?'Berikan Perintah':'berikan perintah';
    target=pendingTarget;pendingTarget=null;targetInvalid=false;triggerSession=null;
    if(!target && window.previewVoiceTriggers){var triggerConfig=window.previewVoiceTriggers.load();if(triggerConfig.enabled)triggerSession=window.previewVoiceTriggers.session(triggerConfig);}
    which.setAttribute('aria-expanded','true');position();animatePanel(true,true);startRecognition();
  }
  function stopRecognition(){session++;stopMeter();listening=false;partialText='';var r=recognition;recognition=null;if(r){try{r.abort();}catch(e){}}}
  function close(restore,message){
    if(!active)return;hideMascot();var previous=control;active=false;stopRecognition();box.value='';updateRobotExpression();box.setAttribute('aria-hidden','true');box.style.pointerEvents='none';panel.setAttribute('aria-hidden','true');panel.inert=true;
    animatePanel(false,restore);
    if(previous){previous.setAttribute('aria-expanded','false');if(restore && !previous.hidden)previous.focus();}
    status.textContent=message || 'Simulasi suara selesai; tidak ada perintah yang dijalankan.';control=null;target=null;targetInvalid=false;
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
    if(triggerSession){
      // Typed preview text is evaluated afresh; recognition results use their actual segments.
      var selected=triggerSession;if(text!==finalText.trim()){selected=window.previewVoiceTriggers.session(window.previewVoiceTriggers.load());selected.accept(text,performance.now());}
      var triggerMode=selected.mode(),triggerContent=selected.content();
      if(triggerMode==='chat'){status.textContent='Chatbot lokal belum tersedia.';return;}
      if(!triggerMode || !triggerContent){status.textContent='Ucapkan kata pemicu dan isinya, lalu tekan centang.';return;}
      text=(triggerMode==='command'?'yo ':'ketik ')+triggerContent;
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
  // Positions are fractions of an edge so they survive zoom and viewport changes.
  var positionKey='gt30-voice-position',savedPosition=null;
  try {var stored=JSON.parse(localStorage.getItem(positionKey));if(stored && ['left','right','top','bottom'].includes(stored.edge) && Number.isFinite(stored.fraction))savedPosition={edge:stored.edge,fraction:Math.max(0,Math.min(1,stored.fraction))};}catch(ignored){}
  function limits(){
    var left=fab.style.left,top=fab.style.top,right=fab.style.right,bottom=fab.style.bottom;
    fab.style.left='';fab.style.top='';fab.style.right='';fab.style.bottom='';
    var css=getComputedStyle(fab),mx=Math.max(0,parseFloat(css.right)||0),my=Math.max(0,parseFloat(css.bottom)||0),size=fab.offsetWidth,w=screen.clientWidth,h=screen.clientHeight;
    fab.style.left=left;fab.style.top=top;fab.style.right=right;fab.style.bottom=bottom;
    var x1=Math.min(w/2,mx+size/2),y1=Math.min(h/2,my+size/2);return {x1:x1,x2:w-x1,y1:y1,y2:h-y1,size:size};
  }
  function place(edge){
    if(!edge){fab.style.left='';fab.style.top='';fab.style.right='';fab.style.bottom='';return;}
    var q=limits(),x=edge.edge==='left'?q.x1:edge.edge==='right'?q.x2:q.x1+(q.x2-q.x1)*edge.fraction;
    var y=edge.edge==='top'?q.y1:edge.edge==='bottom'?q.y2:q.y1+(q.y2-q.y1)*edge.fraction;
    fab.style.left=(x-q.size/2)+'px';fab.style.top=(y-q.size/2)+'px';fab.style.right='auto';fab.style.bottom='auto';
  }
  function nearest(x,y){
    var q=limits();x=Math.max(q.x1,Math.min(q.x2,x));y=Math.max(q.y1,Math.min(q.y2,y));
    var d=[x-q.x1,q.x2-x,y-q.y1,q.y2-y],n=d.indexOf(Math.min.apply(null,d));
    return {edge:['left','right','top','bottom'][n],fraction:n<2?(q.y2===q.y1?.5:(y-q.y1)/(q.y2-q.y1)):(q.x2===q.x1?.5:(x-q.x1)/(q.x2-q.x1))};
  }
  function store(edge){savedPosition=edge;try{localStorage.setItem(positionKey,JSON.stringify(edge));}catch(ignored){}place(edge);status.textContent='Posisi tombol suara disimpan.';}
  fab.setAttribute('aria-keyshortcuts','Alt+ArrowLeft Alt+ArrowRight Alt+ArrowUp Alt+ArrowDown');
  fab.title='Panel suara. Ketuk, ketuk lagi dan tahan untuk memindahkan; Alt dan tombol panah untuk memilih tepi.';
  fab.addEventListener('keydown',function(e){var edge={ArrowLeft:'left',ArrowRight:'right',ArrowUp:'top',ArrowDown:'bottom'}[e.key];if(e.altKey && edge){e.preventDefault();store({edge:edge,fraction:.5});}});
  place(savedPosition);window.addEventListener('resize',function(){place(savedPosition);position();});
  function register(button){var held=false,down=false,dragging=false,second=false,pending=false,suppressClick=false,timer,tapTimer,pointerId,startX,startY,dx,dy,origin;
    function focusedTarget(){var el=document.activeElement;return el && el!==box && (el instanceof HTMLTextAreaElement || el instanceof HTMLInputElement && ['text','search','email','url','tel'].includes(el.type)) && !el.disabled && !el.readOnly && el.selectionStart!=null ? {el:el,start:el.selectionStart,end:el.selectionEnd,value:el.value}:null;}
    function screenPoint(e){var r=screen.getBoundingClientRect(),k=r.width/screen.offsetWidth||1;return {x:(e.clientX-r.left)/k,y:(e.clientY-r.top)/k};}
    button.setAttribute('aria-expanded','false');
    button.addEventListener('pointerdown',function(e){if(e.button!==0 || active)return;pendingTarget=focusedTarget();down=true;held=false;dragging=false;suppressClick=false;pointerId=e.pointerId;second=pending;pending=false;clearTimeout(tapTimer);startX=e.clientX;startY=e.clientY;origin=savedPosition;
      var r=button.getBoundingClientRect(),k=screen.getBoundingClientRect().width/screen.offsetWidth||1;dx=(r.left+r.width/2-e.clientX)/k;dy=(r.top+r.height/2-e.clientY)/k;
      if(button.setPointerCapture)button.setPointerCapture(e.pointerId);
      timer=setTimeout(function(){if(!down)return;if(second && button===fab){dragging=true;status.textContent='Seret tombol suara di sepanjang tepi layar.';}else {held=true;show(button);}},500);
    });
    button.addEventListener('pointermove',function(e){if(!down || e.pointerId!==pointerId)return;
      if(dragging){var q=screenPoint(e);place(nearest(q.x+dx,q.y+dy));e.preventDefault();}
      else if(Math.hypot(e.clientX-startX,e.clientY-startY)>24){clearTimeout(timer);down=false;suppressClick=true;if(held)close(false);}
    });
    function release(e){if(!down || e.pointerId!==pointerId)return;down=false;clearTimeout(timer);
      if(dragging){suppressClick=true;if(e.type==='pointercancel')place(origin);else {var q=screenPoint(e);store(nearest(q.x+dx,q.y+dy));}return;}
      if(held){suppressClick=true;if(e.type==='pointercancel')close(false);else if(recognition){stopMeter();try{recognition.stop();}catch(err){}}return;}
      if(e.type==='pointercancel'){suppressClick=false;return;}
      suppressClick=true;if(second){show(button);return;}
      pending=true;tapTimer=setTimeout(function(){if(pending){pending=false;show(button);}},301);
    }
    button.addEventListener('pointerup',release);button.addEventListener('pointercancel',release);
    button.addEventListener('click',function(e){if(suppressClick){suppressClick=false;return;}if(e.detail===0 || !e.isTrusted)show(button);});
    return function(){clearTimeout(timer);clearTimeout(tapTimer);pending=false;down=false;dragging=false;suppressClick=false;};
  }
  var cancelHome=register(home),cancelFab=register(fab);document.getElementById('voiceApprove').addEventListener('click',approve);document.getElementById('voiceCancel').addEventListener('click',function(){close(true);});
  document.addEventListener('focusin',function(e){if(active && target && e.target!==target.el && e.target!==box && e.target!==document.getElementById('voiceApprove') && e.target!==document.getElementById('voiceCancel') && e.target!==control) targetInvalid=true;});
  box.addEventListener('input',function(){finalText=box.value;partialText='';resizeText();});window.addEventListener('resize',position);
  var pages=['drawerPage','superPage','clockPage','calendarPage','weatherPage','timetablePage','notesPage','pathDraw','systemPanelPreview','previewSettings','farmEditor'].map(function(id){return document.getElementById(id);}).filter(Boolean);
  function update(){
    cancelHome();cancelFab();if(active)close(false);else if(panelAnimation && sharedOpen){stopAnimations();box.hidden=true;panel.hidden=true;screen.classList.remove('voice-control-open','shared-voice-open');sharedOpen=false;}
    var farm=document.getElementById('farmEditor'),next=farmScreen && farm && !farm.hidden ? farmScreen : mainScreen;
    if(next!==screen){screen.classList.remove('voice-control-open','shared-voice-open');screen=next;[status,robotWrap,box,panel,fab].forEach(function(el){screen.appendChild(el);});}
    if(farmScreen)farmScreen.dataset.voiceTheme=document.getElementById('superPage').dataset.theme||'light';
    place(savedPosition);home.hidden=pages.some(function(page){return !page.hidden;});
  }
  update();if(typeof MutationObserver!=='undefined'){var observer=new MutationObserver(update);pages.forEach(function(page){observer.observe(page,{attributes:true,attributeFilter:['hidden']});});
    new MutationObserver(function(){if(farmScreen)farmScreen.dataset.voiceTheme=document.getElementById('superPage').dataset.theme||'light';}).observe(document.getElementById('superPage'),{attributes:true,attributeFilter:['data-theme']});
    new MutationObserver(function(){place(savedPosition);position();}).observe(mainScreen,{attributes:true,attributeFilter:['data-button-size']});
  }
})();

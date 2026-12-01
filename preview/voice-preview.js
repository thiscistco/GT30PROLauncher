/* Design-only preview: typing here simulates transcript; no microphone or commands. */
(function () {
  'use strict';
  var home=document.getElementById('homeVoice'), fab=document.getElementById('appVoiceFab');
  var panel=document.getElementById('voiceReview'), box=document.getElementById('voiceTranscript');
  var status=document.getElementById('voicePreviewStatus'), screen=document.querySelector('.screen');
  if(!home || !fab || !panel || !box || !status || !screen) return;
  var active=false, control=null, textAnimation=null;
  function cancelTextAnimation(){if(textAnimation){textAnimation.cancel();textAnimation=null;}}
  function motionAllowed(){return !!(window.matchMedia && !window.matchMedia('(prefers-reduced-motion: reduce)').matches && box.animate);}
  function resizeText(){
    box.style.height='0px'; var max=Math.max(38,screen.clientHeight-90);
    box.style.height=Math.min(max,Math.max(box.scrollHeight,control ? control.offsetHeight : 38))+'px';
    box.style.overflowY=box.scrollHeight>max?'auto':'hidden';
  }
  function position(){
    if(!active || !control) return;
    var s=screen.getBoundingClientRect(), f=control.getBoundingClientRect();
    var back=document.getElementById('calendarBack'), calendar=document.getElementById('calendarPage');
    var left=calendar && !calendar.hidden && back ? back.getBoundingClientRect().left-s.left : 8;
    var bottom=s.bottom-f.bottom, center=s.right-f.right+f.width/2;
    panel.style.right=(center-panel.offsetWidth/2)+'px'; panel.style.bottom=(bottom-4)+'px';
    box.style.left=left+'px'; box.style.right=(center+panel.offsetWidth/2+8)+'px'; box.style.bottom=bottom+'px'; resizeText();
  }
  function show(which){
    if(active) return;
    var openingFrom=(!box.hidden && textAnimation) ? getComputedStyle(box) : null;
    var startTransform=openingFrom ? openingFrom.transform : 'scaleX(0)', startOpacity=openingFrom ? openingFrom.opacity : 0;
    cancelTextAnimation(); active=true; control=which; panel.hidden=false; box.hidden=false; box.removeAttribute('aria-hidden'); box.style.pointerEvents=''; screen.classList.add('voice-control-open');
    which.setAttribute('aria-expanded','true'); status.textContent='Simulasi desain: preview tidak mengakses mikrofon atau menjalankan perintah suara.';
    position();
    if(motionAllowed()) textAnimation=box.animate([{transform:startTransform,opacity:startOpacity},{transform:'scaleX(1)',opacity:1}],{duration:240,easing:'ease-out'});
    if(window.matchMedia && !window.matchMedia('(prefers-reduced-motion: reduce)').matches && panel.animate)
      panel.animate([{transform:'scaleY(.2)',opacity:0},{transform:'scaleY(1)',opacity:1}],{duration:240,easing:'ease-out'});
  }
  function close(restore){
    if(!active)return; var previous=control; active=false; panel.hidden=true; box.value=''; box.setAttribute('aria-hidden','true'); box.style.pointerEvents='none'; screen.classList.remove('voice-control-open');
    var current=getComputedStyle(box), closingTransform=current.transform==='none' ? 'scaleX(1)' : current.transform, closingOpacity=current.opacity;
    cancelTextAnimation();
    if(motionAllowed() && restore) {
      textAnimation=box.animate([{transform:closingTransform,opacity:closingOpacity},{transform:'scaleX(0)',opacity:0}],{duration:220,easing:'ease-in',fill:'forwards'});
      var closing=textAnimation; closing.onfinish=function(){if(!active)box.hidden=true;if(textAnimation===closing)textAnimation=null;closing.cancel();};
    } else box.hidden=true;
    if(previous){previous.setAttribute('aria-expanded','false'); if(restore && !previous.hidden) previous.focus();}
    status.textContent='Simulasi suara selesai; tidak ada perintah yang dijalankan.'; control=null;
  }
  function register(button){
    var held=false, down=false, suppressClick=false, timer;
    button.setAttribute('aria-expanded','false');
    button.addEventListener('pointerdown',function(e){if(e.button!==0)return;down=true;held=false;suppressClick=false;if(button.setPointerCapture)button.setPointerCapture(e.pointerId);timer=setTimeout(function(){if(!down)return;held=true;show(button);},500);});
    function release(e){if(!down)return;down=false;clearTimeout(timer);if(held)suppressClick=true;if(e.type==='pointercancel'){suppressClick=true;if(held)close(false);}}
    button.addEventListener('pointerup',release);button.addEventListener('pointercancel',release);
    button.addEventListener('click',function(){if(suppressClick){suppressClick=false;return;}show(button);});
  }
  register(home); register(fab);
  document.getElementById('voiceApprove').addEventListener('click',function(){close(true);});
  document.getElementById('voiceCancel').addEventListener('click',function(){close(true);});
  box.addEventListener('input',resizeText); window.addEventListener('resize',position);
  var pages=['drawerPage','superPage','clockPage','calendarPage','weatherPage','timetablePage','notesPage','pathDraw']
    .map(function(id){return document.getElementById(id);}).filter(Boolean);
  function update(){home.hidden=pages.some(function(page){return !page.hidden;});if(active)close(false);}
  update();
  if(typeof MutationObserver!=='undefined'){var observer=new MutationObserver(update);pages.forEach(function(page){observer.observe(page,{attributes:true,attributeFilter:['hidden']});});}
})();

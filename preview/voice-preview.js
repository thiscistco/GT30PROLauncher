/* Visual animation demo only; this page never activates the microphone. */
(function () {
  'use strict';
  var button=document.getElementById('homeVoice');
  var fab=document.getElementById('appVoiceFab');
  var status=document.getElementById('voicePreviewStatus');
  if (!button || !status) return;
  var bubbles=[document.getElementById('voiceTranscript'),document.getElementById('homeVoiceTranscript')];
  var active=false;
  function showDemo(on) {
    active=on;
    bubbles.forEach(function(bubble,index) { if(bubble) { bubble.hidden=!on || (index===0 ? !button.hidden : button.hidden); bubble.textContent=on ? 'Contoh simulasi: ketik rapat kelas' : ''; } });
    [button,fab].forEach(function(control){ if(control) control.setAttribute('aria-pressed',String(on)); });
    button.classList[on?'add':'remove']('voice-demo');
    status.textContent=on ? 'Simulasi saja: preview tidak mengakses mikrofon atau menjalankan perintah suara.' : 'Simulasi suara berhenti.';
  }
  function register(control) {
    if(!control)return;
    var held=false, down=false, suppressClick=false, holdOwned=false, holdTimer;
    control.addEventListener('pointerdown',function(e) {
      if(e.button!==0)return; down=true; held=false; holdOwned=false; suppressClick=false;
      if(control.setPointerCapture) control.setPointerCapture(e.pointerId);
      holdTimer=setTimeout(function(){if(!down)return; held=true; if(!active) { holdOwned=true; showDemo(true); }},500);
    });
    function release(e) { if(!down)return; down=false; clearTimeout(holdTimer); if(held) { if(holdOwned) showDemo(false); suppressClick=true; } if(e.type==='pointercancel') suppressClick=true; }
    control.addEventListener('pointerup',release); control.addEventListener('pointercancel',release);
    control.addEventListener('click',function(){if(suppressClick){suppressClick=false;return;} showDemo(!active);});
  }
  register(button); register(fab);
  var pages=['drawerPage','superPage','clockPage','calendarPage','weatherPage','timetablePage','notesPage','pathDraw']
    .map(function (id) { return document.getElementById(id); }).filter(Boolean);
  function update() { button.hidden=pages.some(function (page) { return !page.hidden; }); if(active) showDemo(false); }
  update();
  if (typeof MutationObserver !== 'undefined') {
    var observer=new MutationObserver(update);
    pages.forEach(function (page) { observer.observe(page,{attributes:true,attributeFilter:['hidden']}); });
  }
})();

/* Preview-only physical-mm calibration. The saved measurement applies to this
   browser/display/zoom; CSS pixels do not by themselves reveal physical size. */
(function () {
  'use strict';
  var form=document.getElementById('deviceCalibration'), input=document.getElementById('deviceMeasuredWidth');
  var status=document.getElementById('deviceCalibrationStatus'), reset=document.getElementById('deviceCalibrationReset');
  if (!form || !input || !status || !reset) return;
  var key='gt30-preview-device-calibration-v1', initial=1.516, factor=initial, dpr=window.devicePixelRatio;
  try {
    var saved=JSON.parse(localStorage.getItem(key));
    if(saved && Number.isFinite(saved.factor) && saved.factor>=.2 && saved.factor<=8) {
      factor=saved.factor;
      if(saved.dpr!==dpr) status.textContent='Kalibrasi tersimpan, tetapi zoom atau kerapatan browser berubah. Ukur lebar bodi lagi untuk mengkalibrasi ulang.';
      else status.textContent='Kalibrasi tersimpan pada browser ini. Ukur ulang bila layar atau zoom berubah; geser mendatar jika ponsel tidak muat.';
    }
  } catch (ignored) {}
  function apply() { document.documentElement.style.setProperty('--device-mm','calc(1mm * '+factor+')'); }
  apply();
  form.addEventListener('submit',function(event) {
    event.preventDefault();
    var width=Number(input.value), next=factor*75.8/width;
    if(!Number.isFinite(width) || width<10 || width>300 || !Number.isFinite(next) || next<.2 || next>8) {
      status.textContent='Masukkan lebar bodi yang terukur antara 10 dan 300 mm.';return;
    }
    factor=next;dpr=window.devicePixelRatio;apply();
    var persisted=true;
    try { localStorage.setItem(key,JSON.stringify({factor:factor,dpr:dpr})); } catch (ignored) { persisted=false; }
    input.value='';
    status.textContent=persisted ? 'Kalibrasi diterapkan dan disimpan. Ukur kembali bodi untuk memeriksa 75,8 × 163,7 mm.' : 'Kalibrasi diterapkan sementara; browser tidak dapat menyimpan pengaturan.';
  });
  reset.addEventListener('click',function() {
    factor=initial;dpr=window.devicePixelRatio;apply();input.value='';
    try { localStorage.removeItem(key); } catch (ignored) {}
    status.textContent='Kalibrasi awal berdasarkan lebar terukur 50 mm diterapkan kembali.';
  });
  var gameViewport=document.getElementById('farmEditor');
  if(gameViewport) gameViewport.setAttribute('tabindex','0');
  function scrollDevice(direction) {
    var game=document.getElementById('farmEditor');
    var viewport=game && !game.hidden ? game : document.querySelector('.phone-viewport');
    if(viewport) viewport.scrollBy({left:direction*160,behavior:'auto'});
  }
  document.getElementById('deviceScrollLeft').addEventListener('click',function(){scrollDevice(-1);});
  document.getElementById('deviceScrollRight').addEventListener('click',function(){scrollDevice(1);});
  window.addEventListener('resize',function(){
    if(window.devicePixelRatio!==dpr) status.textContent='Zoom atau kerapatan browser berubah. Ukur lebar bodi lagi untuk mengkalibrasi ulang.';
  });
})();

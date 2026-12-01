/* Preview-only physical-mm calibration. Browser CSS pixels alone do not reveal
   the physical size; use one measured dimension to establish the unit. */
(function () {
  'use strict';
  var form=document.getElementById('deviceCalibration'), input=document.getElementById('deviceMeasured');
  var dimension=document.getElementById('deviceMeasureDimension'), label=document.getElementById('deviceMeasuredLabel');
  var status=document.getElementById('deviceCalibrationStatus'), reset=document.getElementById('deviceCalibrationReset');
  var toolbar=document.getElementById('deviceToolbar'), game=document.getElementById('farmEditor');
  var phoneColumn=document.getElementById('phone-col'), viewport=document.querySelector('.phone-viewport');
  if (!form || !input || !dimension || !label || !status || !reset || !toolbar || !game || !phoneColumn || !viewport) return;
  var key='gt30-preview-device-calibration-v1', initial=1.516, factor=initial, dpr=window.devicePixelRatio;
  try {
    var saved=JSON.parse(localStorage.getItem(key));
    if(saved && Number.isFinite(saved.factor) && saved.factor>=.2 && saved.factor<=8) {
      factor=saved.factor;
      if(saved.dpr!==dpr) status.textContent='Kalibrasi tersimpan, tetapi zoom atau kerapatan browser berubah. Ukur bodi lagi untuk mengkalibrasi ulang.';
      else status.textContent='Kalibrasi tersimpan pada browser ini. Ukur ulang bila layar atau zoom berubah; geser mendatar jika ponsel tidak muat.';
    }
  } catch (ignored) {}
  function apply() { document.documentElement.style.setProperty('--device-mm','calc(1mm * '+factor+')'); }
  apply();
  dimension.addEventListener('change',function() {
    label.textContent=(dimension.value==='height'?'Tinggi':'Lebar')+' bodi preview yang diukur (mm)';
    input.value='';
  });
  form.addEventListener('submit',function(event) {
    event.preventDefault();
    var measurement=Number(input.value), target=dimension.value==='height'?163.7:75.8, next=factor*target/measurement;
    if(!Number.isFinite(measurement) || measurement<10 || measurement>500 || !Number.isFinite(next) || next<.2 || next>8) {
      status.textContent='Masukkan hasil pengukuran antara 10 dan 500 mm.';return;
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
  // A single toolbar follows the visible device, not the page header. Moving the
  // existing node keeps its listeners, input and current calibration intact.
  function placeToolbar() {
    if(!game.hidden) { if(toolbar.previousElementSibling!==game) game.insertAdjacentElement('afterend',toolbar); }
    else if(toolbar.previousElementSibling!==viewport) viewport.insertAdjacentElement('afterend',toolbar);
  }
  game.setAttribute('tabindex','0');placeToolbar();
  if(typeof MutationObserver!=='undefined') new MutationObserver(placeToolbar).observe(game,{attributes:true,attributeFilter:['hidden']});
  function scrollDevice(direction) {
    var target=!game.hidden ? game : viewport;
    target.scrollBy({left:direction*160,behavior:'auto'});
  }
  document.getElementById('deviceScrollLeft').addEventListener('click',function(){scrollDevice(-1);});
  document.getElementById('deviceScrollRight').addEventListener('click',function(){scrollDevice(1);});
  window.addEventListener('resize',function(){
    if(window.devicePixelRatio!==dpr) status.textContent='Zoom atau kerapatan browser berubah. Ukur bodi lagi untuk mengkalibrasi ulang.';
  });
})();

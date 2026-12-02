/* Preview-only physical-mm calibration. Browser CSS pixels alone do not reveal
   the physical size; use one measured dimension to establish the unit. */
(function () {
  'use strict';
  var form=document.getElementById('deviceCalibration'), input=document.getElementById('deviceMeasured');
  var dimension=document.getElementById('deviceMeasureDimension'), label=document.getElementById('deviceMeasuredLabel');
  var status=document.getElementById('deviceCalibrationStatus'), reset=document.getElementById('deviceCalibrationReset');
  var toolbar=document.getElementById('deviceToolbar'), zoomToolbar=document.getElementById('deviceZoomToolbar'), game=document.getElementById('farmEditor');
  var phoneColumn=document.getElementById('phone-col'), viewport=document.querySelector('.phone-viewport');
  var zoomOut=document.getElementById('deviceZoomOut'), zoomIn=document.getElementById('deviceZoomIn');
  var zoomReset=document.getElementById('deviceZoomReset'), zoomValue=document.getElementById('deviceZoomValue');
  var zoomNotice=document.getElementById('deviceZoomNotice');
  if (!form || !input || !dimension || !label || !status || !reset || !toolbar || !zoomToolbar || !game || !phoneColumn || !viewport || !zoomOut || !zoomIn || !zoomReset || !zoomValue || !zoomNotice) return;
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
  // Zoom is deliberately separate from physical calibration and is not saved.
  // Only 100% can be used for a real-size measurement.
  var zoomSupported=typeof CSS!=='undefined' && CSS.supports('zoom','1');
  var zoom=zoomSupported ? 50 : 100;
  var calibrate=form.querySelector('button[type="submit"]');
  function updateZoom() {
    document.documentElement.style.setProperty('--preview-zoom',String(zoom/100));
    zoomValue.textContent=zoom+'%';
    zoomOut.disabled=!zoomSupported || zoom<=50;
    zoomIn.disabled=!zoomSupported || zoom>=200;
    zoomReset.disabled=!zoomSupported || zoom===100;
    zoomNotice.hidden=zoomSupported && zoom===100;
    zoomNotice.textContent=zoomSupported ? 'Kembali ke 100% untuk mengukur atau mengubah kalibrasi.' : 'Zoom preview tidak didukung browser ini.';
    input.disabled=dimension.disabled=calibrate.disabled=reset.disabled=zoom!==100;
  }
  zoomOut.addEventListener('click',function(){if(zoomSupported && zoom>50){zoom-=25;updateZoom();}});
  zoomIn.addEventListener('click',function(){if(zoomSupported && zoom<200){zoom+=25;updateZoom();}});
  zoomReset.addEventListener('click',function(){zoom=100;updateZoom();});
  updateZoom();
  dimension.addEventListener('change',function() {
    label.textContent=(dimension.value==='height'?'Tinggi':'Lebar')+' bodi preview yang diukur (mm)';
    input.value='';
  });
  form.addEventListener('submit',function(event) {
    event.preventDefault();
    if(zoom!==100) return;
    var measurement=Number(input.value), target=dimension.value==='height'?163.7:75.8;
    // Height now has a fixed 52px search anchor as well as a scaled physical unit.
    // Recalibrate the whole unit from the measured, adjusted body rather than
    // treating the shortened visual height as a simple proportional scale.
    var currentHeight=168.35*(96/25.4)*factor-52;
    var next=dimension.value==='height' ? (currentHeight*target/measurement+52)/(168.35*(96/25.4)) : factor*target/measurement;
    if(!Number.isFinite(measurement) || measurement<10 || measurement>500 || !Number.isFinite(next) || next<.2 || next>8) {
      status.textContent='Masukkan hasil pengukuran antara 10 dan 500 mm.';return;
    }
    factor=next;dpr=window.devicePixelRatio;apply();
    var persisted=true;
    try { localStorage.setItem(key,JSON.stringify({factor:factor,dpr:dpr})); } catch (ignored) { persisted=false; }
    input.value='';
    status.textContent=persisted ? 'Kalibrasi diterapkan dan disimpan. Ukur kembali bodi; bagian atas mengikuti acuan kamera dan pencarian.' : 'Kalibrasi diterapkan sementara; browser tidak dapat menyimpan pengaturan.';
  });
  reset.addEventListener('click',function() {
    factor=initial;dpr=window.devicePixelRatio;apply();input.value='';
    try { localStorage.removeItem(key); } catch (ignored) {}
    status.textContent='Kalibrasi awal berdasarkan lebar terukur 50 mm diterapkan kembali.';
  });
  // Zoom remains above the visible phone; calibration stays below it.
  // Moving the same nodes preserves listeners, input and calibration state.
  function placeToolbar() {
    if(!game.hidden) {
      if(zoomToolbar.nextElementSibling!==game) game.insertAdjacentElement('beforebegin',zoomToolbar);
      if(toolbar.previousElementSibling!==game) game.insertAdjacentElement('afterend',toolbar);
    } else {
      if(zoomToolbar.nextElementSibling!==viewport) viewport.insertAdjacentElement('beforebegin',zoomToolbar);
      if(toolbar.previousElementSibling!==viewport) viewport.insertAdjacentElement('afterend',toolbar);
    }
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

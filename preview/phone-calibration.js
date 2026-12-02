/* Keep the previously confirmed device calibration; zoom affects the phone and
   both rulers together and never changes the saved physical-unit factor. */
(function () {
  'use strict';
  var zoomToolbar=document.getElementById('deviceZoomToolbar'), game=document.getElementById('farmEditor');
  var viewport=document.querySelector('.phone-viewport');
  var zoomOut=document.getElementById('deviceZoomOut'), zoomIn=document.getElementById('deviceZoomIn'), zoomValue=document.getElementById('deviceZoomValue');
  if(!zoomToolbar || !game || !viewport || !zoomOut || !zoomIn || !zoomValue) return;
  var factor=1.516;
  try {
    var saved=JSON.parse(localStorage.getItem('gt30-preview-device-calibration-v1'));
    if(saved && Number.isFinite(saved.factor) && saved.factor>=.2 && saved.factor<=8) factor=saved.factor;
  } catch (ignored) {}
  document.documentElement.style.setProperty('--device-mm','calc(1mm * '+factor+')');
  var supported=typeof CSS!=='undefined' && CSS.supports('zoom','1');
  var zoom=supported ? 50 : 100;
  function update() {
    document.documentElement.style.setProperty('--preview-zoom',String(zoom/100));
    zoomValue.textContent=zoom+'%';
    zoomOut.disabled=!supported || zoom<=25; zoomIn.disabled=!supported || zoom>=200;
    if(!supported) zoomValue.setAttribute('aria-label','Zoom preview tidak didukung browser ini');
  }
  zoomOut.addEventListener('click',function(){if(supported && zoom>25){zoom-=25;update();}});
  zoomIn.addEventListener('click',function(){if(supported && zoom<200){zoom+=25;update();}});
  update();
  function placeToolbar() {
    if(!game.hidden) {
      if(zoomToolbar.nextElementSibling!==game) game.insertAdjacentElement('beforebegin',zoomToolbar);
    } else if(zoomToolbar.nextElementSibling!==viewport) viewport.insertAdjacentElement('beforebegin',zoomToolbar);
  }
  game.setAttribute('tabindex','0'); placeToolbar();
  if(typeof MutationObserver!=='undefined') new MutationObserver(placeToolbar).observe(game,{attributes:true,attributeFilter:['hidden']});
})();

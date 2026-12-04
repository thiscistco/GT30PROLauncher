/* Keep the navigation surface aligned with the HUD frame and clear of the FAB. */
(function (root, factory) {
  var api=factory();
  if (typeof module==='object' && module.exports) module.exports=api;
  if (root && root.document) api.mount(root);
})(typeof window!=='undefined' ? window : null, function () {
  'use strict';
  function margins(stage,hud,fab,scale,gap,screen) {
    if (!Number.isFinite(scale) || scale<=0 || stage.width<=0) return null;
    var width=stage.width/scale;
    var desired=screen ? screen.left+(screen.right-fab.right) : hud.left;
    var left=Math.max(-0.635*96/25.4,Math.min(width,(desired-stage.left)/scale - 0.635*96/25.4));
    var right=Math.max(0,Math.min(width-left,(stage.right-fab.left)/scale+gap));
    return {left:left,right:right};
  }
  function mount(win) {
    var doc=win.document, page=doc.getElementById('clockPage'), stage=page && page.querySelector('.clock-stage');
    var hud=doc.getElementById('clockHud'), bar=doc.getElementById('clockTabs'), fab=doc.getElementById('appVoiceFab'), screen=page && page.parentElement;
    if(!page || !stage || !hud || !bar || !fab) return;
    var scheduled=false;
    function update() {
      scheduled=false;
      if(page.hidden) return;
      var box=stage.getBoundingClientRect(), hudBox=hud.getBoundingClientRect(), fabBox=fab.getBoundingClientRect();
      var scale=box.width/stage.offsetWidth;
      if(!fabBox.width || !hudBox.width) return;
      var m=margins(box,hudBox,fabBox,scale,2.54*96/25.4,screen && screen.getBoundingClientRect());
      if(!m) return;
      var left=m.left+'px',right=m.right+'px';
      if(bar.style.marginLeft!==left) bar.style.marginLeft=left;
      if(bar.style.marginRight!==right) bar.style.marginRight=right;
      var active=bar.querySelector('[aria-pressed="true"]');
      if(active) {
        var item=active.getBoundingClientRect(), area=bar.getBoundingClientRect();
        if(item.right>area.right) bar.scrollLeft+=(item.right-area.right)/scale;
        else if(item.left<area.left) bar.scrollLeft-=(area.left-item.left)/scale;
      }
    }
    function schedule() { if(!scheduled) { scheduled=true; win.requestAnimationFrame(update); } }
    if(win.ResizeObserver) { var observer=new win.ResizeObserver(schedule); observer.observe(stage); observer.observe(hud); observer.observe(fab); }
    if(win.MutationObserver) new win.MutationObserver(schedule).observe(page,{attributes:true,attributeFilter:['hidden']});
    win.addEventListener('resize',schedule);
    schedule();
  }
  return {margins:margins,mount:mount};
});

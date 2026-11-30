/* Remove only the previous farm design; other application data is untouched. */
(function () {
  'use strict';
  var root = document.getElementById('farmEditor');
  if (!root) return;
  var error = document.getElementById('farmResetError');
  function resetOldDesign() {
    try {
      localStorage.removeItem('gt30_farm_design_v1');
      if (localStorage.getItem('gt30_farm_design_v1') !== null) throw new Error('Penyimpanan tidak dapat dihapus');
      error.hidden = true;
    } catch (e) { error.hidden = false; }
  }
  resetOldDesign();
  var tab = document.getElementById('tabFarmEditor');
  if (tab) tab.addEventListener('click', resetOldDesign);
})();

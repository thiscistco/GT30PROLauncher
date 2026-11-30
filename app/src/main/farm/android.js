(function(){
  var root=document.getElementById('farmEditor');
  if(/(?:\?|&)theme=dark(?:&|$)/.test(location.search)){root.dataset.theme='dark';document.documentElement.classList.add('dark');}
})();

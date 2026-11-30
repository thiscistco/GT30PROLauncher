(function(){
  var root=document.getElementById('farmEditor');
  if(/(?:\?|&)theme=dark(?:&|$)/.test(location.search)){root.dataset.theme='dark';document.documentElement.classList.add('dark');}
  var button=document.getElementById('farmTheme');
  button.addEventListener('click',function(){setTimeout(function(){document.documentElement.classList.toggle('dark',root.dataset.theme==='dark');},0);});
})();

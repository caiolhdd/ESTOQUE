// Busca em [data-search], abas de filtro e abertura de diálogos.
document.querySelectorAll('[data-filter]').forEach(input=>{
  const scope=document.querySelector(input.dataset.filter);
  input.addEventListener('input',()=>{
    const q=input.value.trim().toLowerCase();
    scope.querySelectorAll('[data-search]').forEach(el=>el.hidden=!el.dataset.search.includes(q));
  });
});
document.querySelectorAll('.tabs[data-scope]').forEach(tabs=>{
  const scope=document.querySelector(tabs.dataset.scope);
  tabs.querySelectorAll('button').forEach(b=>b.addEventListener('click',()=>{
    tabs.querySelectorAll('button').forEach(x=>x.setAttribute('aria-pressed',x===b));
    scope.querySelectorAll('[data-state]').forEach(el=>el.classList.toggle('tab-hidden',!!b.dataset.value&&el.dataset.state!==b.dataset.value));
  }));
});
document.querySelectorAll('[data-open]').forEach(b=>b.addEventListener('click',()=>document.getElementById(b.dataset.open).showModal()));
document.querySelectorAll('dialog').forEach(d=>{
  d.querySelectorAll('[data-close]').forEach(b=>b.addEventListener('click',()=>d.close()));
  d.addEventListener('click',e=>{if(e.target===d)d.close();});
});

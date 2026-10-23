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
// Linhas repetíveis: data-add-row="#template" data-target="#container"; data-remove-row remove a linha.
document.querySelectorAll('[data-add-row]').forEach(b=>{
  const add=()=>{const row=document.querySelector(b.dataset.addRow).content.firstElementChild.cloneNode(true);document.querySelector(b.dataset.target).append(row);row.querySelector('select,input')?.focus();};
  b.addEventListener('click',add); add();
});
document.addEventListener('click',e=>{const r=e.target.closest('[data-remove-row]');if(r)r.closest('.item-row').remove();});

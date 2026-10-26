// Combobox pesquisável (padrão shadcn Combobox) sobre um <select data-combobox>, simples ou múltiplo.
// O select continua no formulário (envio e validação); o usuário só interage com o botão e a lista.
const CHECK='<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M20 6 9 17l-5-5"/></svg>';
const norm=t=>t.normalize('NFD').replace(/[̀-ͯ]/g,'').toLowerCase();
const esc=t=>t.replace(/&/g,'&amp;').replace(/</g,'&lt;');

function combobox(sel){
  if(sel.dataset.cbReady)return;
  sel.dataset.cbReady='1';
  const multi=sel.multiple;
  const placeholder=sel.dataset.placeholder||(!multi&&sel.options[0]?.value===''?sel.options[0].text:'Selecione');
  const wrap=document.createElement('div');wrap.className='combo';
  sel.before(wrap);wrap.append(sel);sel.classList.add('combo-native');sel.tabIndex=-1;

  const btn=document.createElement('button');
  btn.type='button';btn.className='combo-trigger';
  btn.setAttribute('aria-haspopup','listbox');btn.setAttribute('aria-expanded','false');
  if(sel.getAttribute('aria-label'))btn.setAttribute('aria-label',sel.getAttribute('aria-label'));
  if(sel.id){document.querySelector('label[for="'+sel.id+'"]')?.setAttribute('for',sel.id+'-cb');btn.id=sel.id+'-cb';}

  const pop=document.createElement('div');pop.className='combo-pop';pop.hidden=true;
  pop.innerHTML='<input type="search" class="combo-search" placeholder="Pesquisar…" aria-label="Pesquisar">'+
    '<div class="combo-list" role="listbox"'+(multi?' aria-multiselectable="true"':'')+'></div>'+
    '<div class="combo-empty" hidden>Nenhum resultado.</div>';
  wrap.append(btn,pop);
  const list=pop.querySelector('.combo-list'),search=pop.querySelector('input'),empty=pop.querySelector('.combo-empty');

  const label=()=>{
    const chosen=[...sel.selectedOptions].filter(o=>o.value!=='');
    btn.innerHTML='<span class="'+(chosen.length?'':'combo-ph')+'">'+(chosen.length?chosen.map(o=>esc(o.text)).join(', '):esc(placeholder))+'</span>';
    btn.title=chosen.map(o=>o.text).join(', ');
  };
  const opts=()=>[...list.querySelectorAll('.combo-opt')];
  const build=()=>{
    list.innerHTML='';
    const add=(o,parent)=>{
      if(o.value==='')return;
      const d=document.createElement('div');
      d.className='combo-opt';d.setAttribute('role','option');d.dataset.value=o.value;d.dataset.text=norm(o.text+' '+(o.dataset.busca||''));
      // Outros nomes do item: a busca também acha por eles e eles aparecem embaixo do nome.
      d.innerHTML='<span class="combo-check">'+CHECK+'</span><span>'+esc(o.text)+(o.dataset.busca?'<small class="combo-apelidos">também: '+esc(o.dataset.busca)+'</small>':'')+'</span>';
      if(o.disabled)d.setAttribute('aria-disabled','true');
      d.setAttribute('aria-selected',String(o.selected));
      parent.append(d);
    };
    [...sel.children].forEach(n=>{
      if(n.tagName!=='OPTGROUP'){add(n,list);return;}
      const g=document.createElement('div');g.className='combo-group';
      g.innerHTML='<div class="combo-group-label">'+esc(n.label)+'</div>';
      [...n.children].forEach(o=>add(o,g));list.append(g);
    });
  };
  let active=null;
  const setActive=d=>{active?.classList.remove('active');active=d||null;active?.classList.add('active');active?.scrollIntoView({block:'nearest'});};
  // Cada palavra digitada precisa aparecer no texto (ignora acentos): "id face control" acha "ID FACE — CONTROL ID".
  const filter=()=>{
    const words=norm(search.value.trim()).split(/\s+/).filter(Boolean);let any=false;
    opts().forEach(d=>{const ok=words.every(w=>d.dataset.text.includes(w));d.hidden=!ok;any=any||ok;});
    list.querySelectorAll('.combo-group').forEach(g=>g.hidden=!g.querySelector('.combo-opt:not([hidden])'));
    empty.hidden=any;
    setActive(opts().find(d=>!d.hidden&&!d.hasAttribute('aria-disabled')));
  };
  // Dentro de um <dialog> a lista é fixa na tela (senão o diálogo a corta) e abre para cima se faltar espaço embaixo.
  const place=()=>{
    if(!sel.closest('dialog'))return;
    const r=btn.getBoundingClientRect(),w=Math.min(Math.max(r.width,260),innerWidth-16),left=Math.min(r.left,innerWidth-w-8);
    Object.assign(pop.style,{left:left+'px',width:w+'px',top:(r.bottom+4)+'px'});
    if(r.bottom+pop.offsetHeight+8>innerHeight&&r.top>pop.offsetHeight+8)pop.style.top=(r.top-pop.offsetHeight-4)+'px';
  };
  const open=()=>{build();pop.hidden=false;btn.setAttribute('aria-expanded','true');search.value='';filter();place();search.focus();};
  sel.closest('dialog')?.addEventListener('scroll',()=>{if(!pop.hidden)place();},true);
  const close=()=>{pop.hidden=true;btn.setAttribute('aria-expanded','false');};
  const choose=d=>{
    if(!d||d.hasAttribute('aria-disabled'))return;
    const o=[...sel.options].find(x=>x.value===d.dataset.value);
    if(multi){o.selected=!o.selected;d.setAttribute('aria-selected',String(o.selected));}
    else{sel.value=o.value;close();btn.focus();}
    sel.dispatchEvent(new Event('change',{bubbles:true}));label();
  };

  btn.addEventListener('click',()=>pop.hidden?open():close());
  search.addEventListener('input',filter);
  list.addEventListener('click',e=>choose(e.target.closest('.combo-opt')));
  list.addEventListener('mousemove',e=>{const d=e.target.closest('.combo-opt');if(d&&!d.hasAttribute('aria-disabled'))setActive(d);});
  pop.addEventListener('keydown',e=>{
    const vis=opts().filter(d=>!d.hidden&&!d.hasAttribute('aria-disabled')),i=vis.indexOf(active);
    if(e.key==='ArrowDown'){e.preventDefault();setActive(vis[Math.min(i+1,vis.length-1)]);}
    else if(e.key==='ArrowUp'){e.preventDefault();setActive(vis[Math.max(i-1,0)]);}
    else if(e.key==='Enter'){e.preventDefault();choose(active);}
    else if(e.key==='Escape'){e.preventDefault();e.stopPropagation();close();btn.focus();}
  });
  document.addEventListener('click',e=>{if(!wrap.contains(e.target))close();});
  sel.addEventListener('invalid',()=>btn.classList.add('combo-invalid'));
  sel.addEventListener('change',()=>{btn.classList.remove('combo-invalid');label();});
  label();
}
document.querySelectorAll('select[data-combobox]').forEach(combobox);

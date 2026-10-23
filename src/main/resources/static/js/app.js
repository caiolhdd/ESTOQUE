// Menu lateral: no desktop recolhe em ícones (lembrado no navegador); no celular abre como gaveta.
const root=document.documentElement, narrow=matchMedia('(max-width:900px)');
const save=(k,v)=>{try{localStorage.setItem(k,v)}catch(e){}}, load=k=>{try{return localStorage.getItem(k)}catch(e){return null}};
document.querySelectorAll('[data-sidebar-toggle]').forEach(b=>b.addEventListener('click',()=>{
  if(narrow.matches){root.classList.toggle('sidebar-open');return;}
  save('sidebar',root.classList.toggle('sidebar-collapsed')?'recolhida':'aberta');
}));
document.querySelectorAll('[data-sidebar-close]').forEach(b=>b.addEventListener('click',()=>root.classList.remove('sidebar-open')));
document.addEventListener('keydown',e=>{if(e.key==='Escape')root.classList.remove('sidebar-open');});

// Filtros combinados: busca (data-filter), abas (.tabs[data-scope]) e selects (data-filter-field) agem juntos sobre o mesmo escopo.
const scopes=new Map();
const scopeOf=sel=>{if(!scopes.has(sel))scopes.set(sel,{el:document.querySelector(sel),tests:{}});return scopes.get(sel);};
const itemsOf=s=>[...s.el.children].filter(e=>'search' in e.dataset||'state' in e.dataset);
function applyFilters(s){
  itemsOf(s).forEach(el=>{el.classList.remove('tab-hidden');el.classList.toggle('filtered',!Object.values(s.tests).every(t=>t(el)));});
  s.el.closest('table.data-table')?.dispatchEvent(new Event('dt:refresh'));
}
document.querySelectorAll('[data-filter]').forEach(input=>{
  const s=scopeOf(input.dataset.filter);
  const run=()=>{const q=input.value.trim().toLowerCase();s.tests.search=el=>!q||(el.dataset.search||'').includes(q);applyFilters(s);};
  input.addEventListener('input',run);
});
document.querySelectorAll('.tabs[data-scope]').forEach(tabs=>{
  const s=scopeOf(tabs.dataset.scope);
  const pick=b=>{tabs.querySelectorAll('button').forEach(x=>x.setAttribute('aria-pressed',x===b));const v=b.dataset.value;s.tests.tab=el=>!v||el.dataset.state===v;applyFilters(s);};
  tabs.querySelectorAll('button').forEach(b=>b.addEventListener('click',()=>pick(b)));
  pick(tabs.querySelector('[aria-pressed="true"]')||tabs.querySelector('button'));
});
document.querySelectorAll('select[data-filter-field]').forEach(sel=>{
  const s=scopeOf(sel.dataset.scope), field=sel.dataset.filterField;
  sel.addEventListener('change',()=>{const v=sel.value;s.tests[field]=el=>!v||(el.dataset[field]||'')===v;applyFilters(s);});
});

// Tabela de dados (padrão shadcn data-table): ordenar pelo cabeçalho, escolher colunas e paginar.
const SORT_ICON='<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m21 16-4 4-4-4"/><path d="M17 20V4"/><path d="m3 8 4-4 4 4"/><path d="M7 4v16"/></svg>';
document.querySelectorAll('table.data-table').forEach(table=>{
  const body=table.tBodies[0], key='dt:'+(table.id||location.pathname);
  const rows=()=>[...body.rows].filter(r=>'search' in r.dataset||'state' in r.dataset);
  let page=0, size=Number(load(key+':size'))||10;

  const footer=document.createElement('div');footer.className='dt-footer';
  footer.innerHTML='<span class="dt-count"></span><div class="pager"><label class="sub" style="display:inline">Linhas</label><select aria-label="Linhas por página">'+[10,25,50,100].map(n=>`<option${n===size?' selected':''}>${n}</option>`).join('')+'</select><button class="btn ghost sm" type="button" data-prev>Anterior</button><button class="btn ghost sm" type="button" data-next>Próxima</button></div>';
  (table.closest('.table-wrap')||table).after(footer);
  const render=()=>{
    const visible=rows().filter(r=>!r.classList.contains('filtered')), pages=Math.max(1,Math.ceil(visible.length/size));
    page=Math.min(page,pages-1);
    rows().forEach(r=>r.classList.remove('paged-out'));
    visible.forEach((r,i)=>r.classList.toggle('paged-out',i<page*size||i>=(page+1)*size));
    const from=visible.length?page*size+1:0, to=Math.min((page+1)*size,visible.length);
    footer.querySelector('.dt-count').textContent=`${from}–${to} de ${visible.length} ${visible.length===1?'linha':'linhas'}`;
    footer.querySelector('[data-prev]').disabled=page===0; footer.querySelector('[data-next]').disabled=page>=pages-1;
  };
  footer.querySelector('select').addEventListener('change',e=>{size=Number(e.target.value);page=0;save(key+':size',size);render();});
  footer.querySelector('[data-prev]').addEventListener('click',()=>{page--;render();});
  footer.querySelector('[data-next]').addEventListener('click',()=>{page++;render();});
  table.addEventListener('dt:refresh',()=>{page=0;render();});

  [...table.tHead.rows[0].cells].forEach((th,col)=>{
    if(!th.dataset.sort)return;
    th.innerHTML=`<button class="sort" type="button">${th.textContent}${SORT_ICON}</button>`;
    th.querySelector('button').addEventListener('click',()=>{
      const asc=th.getAttribute('aria-sort')!=='ascending';
      table.tHead.rows[0].querySelectorAll('th').forEach(x=>x.removeAttribute('aria-sort'));
      th.setAttribute('aria-sort',asc?'ascending':'descending');
      const val=r=>{const c=r.cells[col];const v=c?.dataset.value??c?.textContent.trim()??'';return th.dataset.sort==='num'?Number(v)||0:v;};
      const sorted=rows().sort((a,b)=>{const x=val(a),y=val(b);const d=typeof x==='number'?x-y:String(x).localeCompare(String(y),'pt-BR',{numeric:true,sensitivity:'base'});return asc?d:-d;});
      sorted.forEach(r=>body.append(r));
      page=0;render();
    });
  });

  // Colunas visíveis: botão [data-columns="#idDaTabela"] na barra de ferramentas.
  document.querySelectorAll(`[data-columns="#${table.id}"]`).forEach(btn=>{
    const hidden=new Set(JSON.parse(load(key+':cols')||'[]'));
    const panel=document.createElement('div');panel.className='menu-panel';panel.hidden=true;
    const setCol=(col,show)=>{[table.tHead.rows[0],...body.rows].forEach(r=>r.cells[col]?.classList.toggle('col-off',!show));};
    [...table.tHead.rows[0].cells].forEach((th,col)=>{
      if(col===0)return;
      const name=th.textContent.trim();
      const label=document.createElement('label');label.innerHTML=`<input type="checkbox"${hidden.has(name)?'':' checked'}> ${name}`;
      label.querySelector('input').addEventListener('change',e=>{setCol(col,e.target.checked);e.target.checked?hidden.delete(name):hidden.add(name);save(key+':cols',JSON.stringify([...hidden]));});
      if(hidden.has(name))setCol(col,false);
      panel.append(label);
    });
    btn.parentElement.append(panel);
    btn.addEventListener('click',e=>{e.stopPropagation();panel.hidden=!panel.hidden;});
    document.addEventListener('click',e=>{if(!panel.contains(e.target))panel.hidden=true;});
  });
  render();
});

// Diálogos
document.querySelectorAll('[data-open]').forEach(b=>b.addEventListener('click',()=>document.getElementById(b.dataset.open).showModal()));
document.querySelectorAll('dialog').forEach(d=>{
  d.querySelectorAll('[data-close]').forEach(b=>b.addEventListener('click',()=>d.close()));
  d.addEventListener('click',e=>{if(e.target===d)d.close();});
});
// Linhas repetíveis: data-add-row="#template" data-target="#container"; data-remove-row remove a linha.
document.querySelectorAll('[data-add-row]').forEach(b=>{
  const add=()=>{const row=document.querySelector(b.dataset.addRow).content.firstElementChild.cloneNode(true);document.querySelector(b.dataset.target).append(row);row.querySelectorAll('select[data-combobox]').forEach(combobox);row.querySelector('.combo-trigger,select,input')?.focus();};
  b.addEventListener('click',add); add();
});
document.addEventListener('click',e=>{const r=e.target.closest('[data-remove-row]');if(r)r.closest('.item-row').remove();});

// Formulário de movimentação: motivos, "Origem"/"Destino" e condição mudam com o tipo (entrada ou saída).
document.querySelectorAll('form[data-movement]').forEach(form=>{
  const type=form.querySelector('[name=type]'), reason=form.querySelector('[name=reason]');
  const sync=()=>{
    const entrada=type.value==='ENTRADA';
    reason.querySelectorAll('option[data-tipos]').forEach(o=>{o.hidden=o.disabled=!o.dataset.tipos.split(' ').includes(type.value);});
    if(reason.selectedOptions[0]?.disabled)reason.value='';
    form.querySelectorAll('[data-when]').forEach(el=>el.hidden=el.dataset.when!==type.value);
    form.querySelector('[data-od-label]').textContent=entrada?'Origem':'Destino';
    form.querySelector('[name=originDestination]').placeholder=entrada?'Fornecedor ou cliente de onde veio':'Cliente ou local para onde vai';
    form.querySelectorAll('[data-when] select').forEach(s=>{if(s.closest('[hidden]'))s.value='';});
  };
  type.addEventListener('change',sync); sync();
});

// Escolher numa lista ou cadastrar novo: o select preenche o campo enviado; "__novo__" mostra o campo para digitar.
document.querySelectorAll('[data-pick-or-new]').forEach(box=>{
  const sel=box.querySelector('select'), input=box.querySelector('input');
  sel.addEventListener('change',()=>{
    const novo=sel.value==='__novo__';
    input.hidden=!novo; input.required=novo; input.value=novo?'':sel.value;
    if(novo)input.focus();
  });
});

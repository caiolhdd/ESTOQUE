// O navegador não sugere dados salvos ("Dados armazenados") por cima dos campos; quem precisa (login, senha) declara o próprio autocomplete.
const semAuto='input:not([autocomplete]),textarea:not([autocomplete])';
document.querySelectorAll(semAuto).forEach(c=>c.setAttribute('autocomplete','off'));
document.addEventListener('focusin',e=>{if(e.target.matches?.(semAuto))e.target.setAttribute('autocomplete','off');},true);
// Menu lateral: no desktop recolhe em ícones (lembrado no navegador); no celular abre como gaveta.
const root=document.documentElement, narrow=matchMedia('(max-width:900px)');
// Paginação padrão das tabelas de listagem: 20 registros por página.
(()=>{const tamanho=20;document.querySelectorAll('table.data-table,table[data-pagination]').forEach(table=>{const body=table.tBodies[0];if(!body)return;const rows=[...body.rows].filter(r=>!r.classList.contains('empty'));if(rows.length<=tamanho)return;let page=0;const nav=document.createElement('div');nav.className='pagination';nav.innerHTML='<button type="button" class="btn ghost sm" data-page-prev>Anterior</button><span data-page-label></span><button type="button" class="btn ghost sm" data-page-next>Próxima</button>';table.closest('.card')?.append(nav);const prev=nav.querySelector('[data-page-prev]'),next=nav.querySelector('[data-page-next]'),label=nav.querySelector('[data-page-label]');const render=()=>{const total=Math.ceil(rows.length/tamanho);rows.forEach((r,i)=>r.hidden=i<page*tamanho||i>=(page+1)*tamanho);prev.disabled=page===0;next.disabled=page>=total-1;label.textContent=`Página ${page+1} de ${total} · ${rows.length} itens`};prev.onclick=()=>{if(page){page--;render()}};next.onclick=()=>{if(page<Math.ceil(rows.length/tamanho)-1){page++;render()}};render()})})();
const save=(k,v)=>{try{localStorage.setItem(k,v)}catch(e){}}, load=k=>{try{return localStorage.getItem(k)}catch(e){return null}};
document.querySelectorAll('[data-sidebar-toggle]').forEach(b=>b.addEventListener('click',()=>{
  if(narrow.matches){root.classList.toggle('sidebar-open');return;}
  save('sidebar',root.classList.toggle('sidebar-collapsed')?'recolhida':'aberta');
}));
document.querySelectorAll('[data-sidebar-close]').forEach(b=>b.addEventListener('click',()=>root.classList.remove('sidebar-open')));
document.addEventListener('keydown',e=>{if(e.key==='Escape')root.classList.remove('sidebar-open');});
document.querySelectorAll('[data-open^="dlg-foto-"]').forEach(botao=>botao.addEventListener('click',()=>{const dialog=document.getElementById(botao.dataset.open),input=dialog?.querySelector('input[type=file]');if(input){dialog?.showModal();setTimeout(()=>input.click(),0)}}));
(()=>{document.querySelectorAll('.sidebar .nav a').forEach(a=>a.addEventListener('click',()=>document.documentElement.classList.add('navegando')))})();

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
  if(sel.value)sel.dispatchEvent(new Event('change')); // filtro já escolhido pela URL (ex.: /estoque?categoria=X)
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
// Dropzone reutilizável: todos os campos de arquivo aceitam clique, arrastar/soltar,
// validação, pré-visualização e remoção antes do envio. O input original permanece
// com o mesmo name para não quebrar os endpoints existentes.
(()=>{
  const links=document.querySelectorAll('[data-photo-view]');if(!links.length)return;let d=document.getElementById('dlg-photo-view');if(!d){d=document.createElement('dialog');d.id='dlg-photo-view';d.className='dialog-photo-view';d.innerHTML='<button type="button" class="icon-btn" data-close-photo aria-label="Fechar">×</button><img alt=""><p></p>';document.body.appendChild(d)}const image=d.querySelector('img'),title=d.querySelector('p');links.forEach(a=>a.addEventListener('click',e=>{e.preventDefault();image.src=a.dataset.photoSrc;image.alt=a.dataset.photoTitle||'Foto';title.textContent=a.dataset.photoTitle||'';d.showModal()}));d.addEventListener('click',e=>{if(e.target===d||e.target.matches('[data-close-photo]'))d.close()});
})();

(()=>{
  const MAX_BYTES=30*1024*1024;
  const tamanho=bytes=>{if(bytes>=1024*1024)return `${(bytes/1024/1024).toFixed(1).replace('.0','')} MB`;return `${Math.max(1,Math.round(bytes/1024))} KB`};
  const extensao=nome=>nome.split('.').pop()?.toLowerCase()||'';
  const aceito=(file,input)=>{
    const accept=(input.accept||'').split(',').map(x=>x.trim().toLowerCase()).filter(Boolean);
    if(!accept.length)return true;
    return accept.some(regra=>regra==='*/*'||(regra.endsWith('/*')&&file.type.startsWith(regra.slice(0,-1)))||regra===file.type||(regra.startsWith('.')&&('.'+extensao(file.name))===regra));
  };
  const setFiles=(input,files)=>{const transferencia=new DataTransfer();files.forEach(f=>transferencia.items.add(f));input.files=transferencia.files;};
  const setup=zone=>{
    if(zone.dataset.dropzoneReady)return;
    const input=zone.querySelector('input[type=file]');
    if(!input)return;
    zone.dataset.dropzoneReady='true';zone.classList.add('dropzone');
    let prompt=zone.querySelector(':scope > .dropzone-prompt');
    if(!prompt){
      const existing=zone.querySelector(':scope > span');
      const texto=existing?.textContent?.trim()||'Arraste o arquivo aqui ou';
      existing?.remove();
      prompt=document.createElement('div');prompt.className='dropzone-prompt';
      prompt.innerHTML=`<span data-dropzone-label>${texto}</span><button type="button" data-dropzone-trigger>Escolher arquivo(s)</button>`;
      zone.prepend(prompt);
    }
    const label=prompt.querySelector('[data-dropzone-label]'),trigger=prompt.querySelector('[data-dropzone-trigger]');
    let lista=zone.querySelector('[data-dropzone-list]')||zone.querySelector('[data-arquivos-selecionados]');
    if(!lista){lista=document.createElement('div');zone.append(lista)}
    lista.classList.add('dropzone-files');lista.dataset.dropzoneList='true';
    let hint=zone.querySelector(':scope > .dropzone-hint');
    if(!hint){hint=document.createElement('div');hint.className='dropzone-hint';hint.textContent=input.accept?.includes('xml')?'XML até 30 MB':'JPEG, PNG ou WebP até 30 MB por arquivo';prompt.after(hint)}
    let status=zone.querySelector(':scope > .dropzone-status');
    if(!status){status=document.createElement('div');status.className='dropzone-status';status.setAttribute('aria-live','polite');zone.append(status)}
    input.classList.add('dropzone-input');input.setAttribute('aria-label',input.getAttribute('aria-label')||'Selecionar arquivos');
    trigger.addEventListener('click',()=>input.click());
    zone.tabIndex=0;
    const render=()=>{
      lista.innerHTML='';
      [...input.files].forEach((file,index)=>{
        const row=document.createElement('div');row.className='dropzone-file';
        if(file.type.startsWith('image/')){const img=document.createElement('img');img.className='dropzone-file-preview';img.alt='Pré-visualização de '+file.name;img.src=URL.createObjectURL(file);row.append(img)}
        else {const icon=document.createElement('span');icon.className='dropzone-file-icon';icon.textContent=extensao(file.name)||'ARQ';row.append(icon)}
        const nome=document.createElement('span');nome.className='dropzone-file-name';nome.title=file.name;nome.textContent=file.name;row.append(nome);
        const tamanhoArquivo=document.createElement('span');tamanhoArquivo.className='dropzone-file-size';tamanhoArquivo.textContent=tamanho(file.size);row.append(tamanhoArquivo);
        const remover=document.createElement('button');remover.type='button';remover.className='dropzone-file-remove';remover.setAttribute('aria-label','Remover '+file.name);remover.textContent='×';remover.addEventListener('click',()=>{const atuais=[...input.files];atuais.splice(index,1);setFiles(input,atuais);render()});row.append(remover);lista.append(row);
      });
      const quantidade=input.files.length;
      label.textContent=quantidade?`${quantidade} arquivo(s) selecionado(s)`:input.multiple?'Arraste arquivos aqui ou':'Arraste um arquivo aqui ou';
      status.textContent=quantidade?`${quantidade} ${quantidade===1?'arquivo pronto':'arquivos prontos'} para envio.`:'';
    };
    const receber=files=>{
      const aceitos=[],erros=[];
      [...files].forEach(file=>{if(!aceito(file,input))erros.push(`${file.name}: formato não aceito`);else if(file.size>MAX_BYTES)erros.push(`${file.name}: ultrapassa 30 MB`);else aceitos.push(file)});
      const atuais=input.multiple?[...input.files]:[];
      const combinados=input.multiple?[...atuais,...aceitos]:aceitos.slice(0,1);
      const unicos=combinados.filter((file,index,array)=>array.findIndex(outro=>outro.name===file.name&&outro.size===file.size&&outro.lastModified===file.lastModified)===index);
      setFiles(input,unicos);status.textContent=erros.length?erros.join(' · '):'';render();
    };
    const receberTransferencia=async transferencia=>{
      const arquivos=[...(transferencia?.files||[])];
      if(!arquivos.length&&transferencia?.items)transferencia.items.forEach(item=>{if(item.kind==='file'){const arquivo=item.getAsFile();if(arquivo)arquivos.push(arquivo)}});
      if(arquivos.length){receber(arquivos);return}
      const uri=(transferencia?.getData?.('text/uri-list')||'').split('\n').map(x=>x.trim()).find(x=>x&&!x.startsWith('#'));
      const html=transferencia?.getData?.('text/html')||'';
      const imagemHtml=html.match(/<img[^>]+src=["']([^"']+)["']/i)?.[1];
      const origem=uri||imagemHtml;
      if(!origem){status.textContent='Não foi possível ler essa origem. Arraste um arquivo do Explorador ou use “Escolher arquivo(s)”.';return}
      try{
        const resposta=await fetch(origem,{credentials:'include'});
        if(!resposta.ok)throw new Error('download');
        const blob=await resposta.blob();
        if(!blob.type.startsWith('image/'))throw new Error('imagem');
        const extensaoImagem=blob.type.split('/')[1]?.replace('jpeg','jpg')||'jpg';
        receber([new File([blob],`imagem-arrastada.${extensaoImagem}`,{type:blob.type,lastModified:Date.now()})]);
      }catch(e){status.textContent='A origem não permitiu ler a imagem. Salve-a no computador ou copie e cole a imagem aqui.'}
    };
    ['dragenter','dragover'].forEach(evento=>zone.addEventListener(evento,e=>{e.preventDefault();e.stopPropagation();if(e.dataTransfer)e.dataTransfer.dropEffect='copy';zone.classList.add('is-dragover','arrastando')}));
    ['dragleave','drop'].forEach(evento=>zone.addEventListener(evento,e=>{e.preventDefault();e.stopPropagation();zone.classList.remove('is-dragover','arrastando')}));
    zone.addEventListener('drop',e=>receberTransferencia(e.dataTransfer));
    zone.addEventListener('paste',e=>{e.preventDefault();receberTransferencia(e.clipboardData)});
    input.addEventListener('change',()=>receber(input.files));
    render();
  };
  const envolver=input=>{
    if(input.closest('[data-dropzone]'))return;
    const rotulo=input.closest('label');
    const zone=document.createElement('div');zone.className='dropzone dropzone-compact';zone.dataset.dropzone='true';
    if(rotulo){rotulo.replaceWith(zone);zone.append(input)}else{input.replaceWith(zone);zone.append(input)}
    setup(zone);
  };
  document.querySelectorAll('[data-area-arrastar]').forEach(area=>{area.dataset.dropzone='true';setup(area)});
  document.querySelectorAll('input[type=file]').forEach(envolver);
  new MutationObserver(mudancas=>mudancas.forEach(m=>m.addedNodes.forEach(no=>{if(no.nodeType!==1)return;if(no.matches?.('[data-area-arrastar]')){no.dataset.dropzone='true';setup(no)};no.querySelectorAll?.('[data-area-arrastar]').forEach(area=>{area.dataset.dropzone='true';setup(area)});no.matches?.('input[type=file]')&&envolver(no);no.querySelectorAll?.('input[type=file]').forEach(envolver)}))).observe(document.body,{childList:true,subtree:true});
})();

// Editor de fotos: permite girar e recortar antes do envio e ao editar uma foto salva.
(()=>{
  const canvasFile=(file,angle)=>new Promise((resolve,reject)=>{const img=new Image();img.onload=()=>{const side=Math.min(img.naturalWidth,img.naturalHeight),sx=(img.naturalWidth-side)/2,sy=(img.naturalHeight-side)/2,c=document.createElement('canvas');c.width=c.height=side;const x=c.getContext('2d');x.translate(side/2,side/2);x.rotate(angle*Math.PI/180);x.drawImage(img,sx,sy,side,side,-side/2,-side/2,side,side);c.toBlob(b=>resolve(new File([b],file.name.replace(/\.[^.]+$/,'.jpg'),{type:'image/jpeg'})),'image/jpeg',.9),'image/jpeg';};img.onerror=reject;img.src=URL.createObjectURL(file)});
  const setFile=(input,file)=>{const dt=new DataTransfer();dt.items.add(file);input.files=dt.files};
  document.querySelectorAll('.foto-editor').forEach(form=>{let angle=0;const input=form.querySelector('[data-editor-file]'),img=form.querySelector('[data-editor-image]');form.querySelector('[data-editor-rotate]')?.addEventListener('click',()=>{angle=(angle+90)%360;img.style.transform=`rotate(${angle}deg)`});input?.addEventListener('change',()=>{const f=input.files[0];if(f){img.src=URL.createObjectURL(f);angle=0}});form.addEventListener('submit',async e=>{e.preventDefault();try{let f=input.files[0];if(!f){const response=await fetch(img.src);const blob=await response.blob();f=new File([blob],'foto.jpg',{type:blob.type||'image/jpeg'})}setFile(input,await canvasFile(f,angle));form.submit()}catch(_){form.submit()}})});
  document.querySelectorAll('.foto-upload').forEach(form=>{const input=form.querySelector('input[type=file]');if(!input)return;const btn=document.createElement('button');btn.type='button';btn.className='btn ghost sm';btn.textContent='Girar 90°';input.closest('.field')?.append(btn);let angle=0;btn.addEventListener('click',()=>angle=(angle+90)%360);form.addEventListener('submit',async e=>{e.preventDefault();try{const fs=[...input.files],out=[];for(const f of fs)out.push(await canvasFile(f,angle));const dt=new DataTransfer();out.forEach(f=>dt.items.add(f));input.files=dt.files;form.submit()}catch(_){form.submit()}})});
})();
// Linhas repetíveis: data-add-row="#template" data-target="#container"; data-remove-row remove a linha.
document.querySelectorAll('[data-add-row]').forEach(b=>{
  const add=()=>{const row=document.querySelector(b.dataset.addRow).content.firstElementChild.cloneNode(true);document.querySelector(b.dataset.target).append(row);row.querySelectorAll('select[data-combobox]').forEach(combobox);row.querySelector('.combo-trigger,select,input')?.focus();};
  b.addEventListener('click',add); add();
});
document.addEventListener('click',e=>{const r=e.target.closest('[data-remove-row]');if(r)r.closest('.item-row').remove();});

// Formulário de movimentação: motivos, "Origem"/"Destino" e condição mudam com o tipo (entrada ou saída).
document.querySelectorAll('form[data-movement]').forEach(form=>{
  const type=form.querySelector('[name=type]'), reason=form.querySelector('[name=motivoId]');
  const aviso=form.querySelector('[data-fluxo-atendimento]'), enviar=form.querySelector('button[type=submit]');
  const syncFluxo=()=>{const atendimento=reason.value==='RETIRADA_FUNCIONARIO';if(aviso)aviso.hidden=!atendimento;if(enviar){enviar.disabled=atendimento;enviar.title=atendimento?'Abra o processo de atendimento para continuar.':'';}const option=reason.querySelector('option[value="RETIRADA_FUNCIONARIO"]');if(option)option.textContent='Atendimento';};
  const sync=()=>{
    const entrada=type.value==='ENTRADA';
    reason.querySelectorAll('option[data-tipos]').forEach(o=>{o.hidden=o.disabled=!o.dataset.tipos.split(' ').includes(type.value);});
    if(reason.selectedOptions[0]?.disabled)reason.value='';
    form.querySelectorAll('[data-when]').forEach(el=>el.hidden=el.dataset.when!==type.value);
    form.querySelector('[data-od-label]').textContent=entrada?'Origem':'Destino';
    form.querySelector('[name=originDestination]').placeholder=entrada?'Fornecedor ou cliente de onde veio':'Cliente ou local para onde vai';
    form.querySelectorAll('[data-when] select').forEach(s=>{if(s.closest('[hidden]'))s.value='';});
    syncFluxo();
  };
  type.addEventListener('change',sync); reason.addEventListener('change',syncFluxo); sync();
});

// Escolher numa lista ou cadastrar novo: o select preenche o campo enviado; "__novo__" mostra o campo para digitar.
document.querySelectorAll('[data-pick-or-new]').forEach(box=>{
  const sel=box.querySelector('select'), input=box.querySelector('input');
  sel.addEventListener('change',()=>{
    const novo=sel.value==='__novo__';
    input.hidden=!novo; input.required=novo; input.value=novo?'':sel.value;
    if(novo)input.focus();
  });
  sel.dispatchEvent(new Event('change'));
});

// Preservação de navegação: pesquisas, filtros, seleções, formulários em andamento e rolagem.
// O estado é por aba (sessionStorage), portanto sobrevive a refresh e ao voltar/avançar sem vazar entre usuários.
(()=>{
  const abas=document.querySelector('[data-atendimento-abas]');
  if(abas){const paineis=[...document.querySelectorAll('[data-atendimento-painel]')];const ativar=v=>{abas.querySelectorAll('[data-atendimento-aba]').forEach(b=>b.setAttribute('aria-selected',b.dataset.atendimentoAba===v));paineis.forEach(p=>p.classList.toggle('tab-hidden',p.dataset.atendimentoPainel!==v));sessionStorage.setItem('atendimento-aba',v)};const inicial=sessionStorage.getItem('atendimento-aba')||'devolucao';abas.addEventListener('click',e=>{const b=e.target.closest('[data-atendimento-aba]');if(b)ativar(b.dataset.atendimentoAba)});ativar(inicial)}
  const chave=`estado-navegacao:${location.pathname}${location.search}`;
  const storage=()=>{try{return sessionStorage}catch(e){return null}};
  const podeSalvar=el=>el instanceof HTMLInputElement||el instanceof HTMLSelectElement||el instanceof HTMLTextAreaElement;
  // Formulários que gravam (POST) sempre mostram o valor do servidor; restaurar ali exibia dados que não foram salvos.
  const ignorar=el=>el.type==='password'||el.type==='file'||el.type==='hidden'||el.disabled||(el.form&&el.form.method.toLowerCase()!=='get');
  const controles=()=>[...document.querySelectorAll('input,select,textarea')].filter(el=>podeSalvar(el)&&!ignorar(el));
  const idControle=(el,i)=>el.id||el.name||`${el.tagName}-${i}`;
  const salvar=()=>{const s=storage();if(!s)return;const valores={scrollX:scrollX,scrollY:scrollY,campos:{}};controles().forEach((el,i)=>{const k=idControle(el,i);valores.campos[k]=el.type==='checkbox'||el.type==='radio'?{valor:el.checked,marcado:true}:{valor:el.value};});try{s.setItem(chave,JSON.stringify(valores))}catch(e){}};
  const restaurar=()=>{const s=storage();if(!s)return;try{const dados=JSON.parse(s.getItem(chave)||'null');if(!dados)return;controles().forEach((el,i)=>{const v=dados.campos?.[idControle(el,i)];if(!v)return;if(el.type==='checkbox'||el.type==='radio')el.checked=!!v.valor;else el.value=v.valor;el.dispatchEvent(new Event('change',{bubbles:true}));});requestAnimationFrame(()=>scrollTo(dados.scrollX||0,dados.scrollY||0));}catch(e){}};
  document.addEventListener('input',salvar,{passive:true});document.addEventListener('change',salvar,{passive:true});addEventListener('scroll',salvar,{passive:true});addEventListener('pagehide',salvar);addEventListener('pageshow',restaurar);restaurar();
  document.querySelectorAll('form').forEach(form=>form.addEventListener('submit',()=>{if(form.method.toLowerCase()!=='get')storage()?.removeItem(chave)}));
})();

// Posse opcional: por padrão o item pertence à equipe; quando necessário, atribui ao técnico.
(()=>{document.querySelectorAll('form[action*="/atendimentos/"]').forEach(form=>{if(!form.action.match(/\/(retirar|devolver)$/)||form.querySelector('[name=tecnicoId]'))return;const original=form.querySelector('select[name=responsavel]');if(!original)return;const bloco=document.createElement('label');bloco.textContent='Responsável pela posse (opcional)';const select=original.cloneNode(true);select.name='tecnicoId';select.required=false;const equipe=document.createElement('option');equipe.value='';equipe.textContent='Equipe do atendimento';select.insertBefore(equipe,select.firstChild);bloco.append(select);original.parentElement.before(bloco)})})();

// Resumo do item: evita repetir quantidades dentro da identificação do produto.
(()=>{document.querySelectorAll('[data-atendimento-painel="devolucao"] table').forEach(t=>{const h=t.querySelectorAll('thead th');['Item','Saiu','Retornou','Consumido','Em aberto','Ações'].forEach((v,i)=>{if(h[i])h[i].textContent=v});const labels=['Item','Saiu','Retornou','Consumido no cliente','Em aberto','Ações'];t.querySelectorAll('tbody tr').forEach(tr=>tr.querySelectorAll('td').forEach((td,i)=>{if(labels[i])td.dataset.label=labels[i]}));t.querySelectorAll('tbody td.lead > .sub').forEach((el,i)=>{if(i===1)el.hidden=true})})})();

// A tela de resumo não repete o conteúdo das telas de retirada e devolução.
(()=>{const m=location.pathname.match(/^\/atendimentos\/(\d+)$/);if(!m)return;document.querySelector('[data-atendimento-abas]')?.remove();document.querySelectorAll('[data-atendimento-painel]').forEach(el=>el.remove());const head=document.querySelector('.page-head');if(head&&!document.querySelector('a[href$="/retirada"]')){const nav=document.createElement('div');nav.className='actions atendimento-acoes';nav.innerHTML=`<a class="btn" href="/atendimentos/${m[1]}/retirada">Registrar retirada</a><a class="btn ghost" href="/atendimentos/${m[1]}/devolucao">Registrar devolução</a>`;head.insertAdjacentElement('afterend',nav)}})();

// Visualização ampliada das fotos da tabela de estoque, sem sair do cadastro.
(()=>{const imagens=document.querySelectorAll('#tabela-estoque img.thumb');if(!imagens.length)return;let dialog=document.getElementById('dlg-foto-estoque');if(!dialog){dialog=document.createElement('dialog');dialog.id='dlg-foto-estoque';dialog.className='dialog-foto-estoque';dialog.innerHTML='<button type="button" class="icon-btn" data-fechar-foto aria-label="Fechar">×</button><img alt="Foto ampliada"><p></p>';document.body.appendChild(dialog);dialog.addEventListener('click',e=>{if(e.target===dialog||e.target.matches('[data-fechar-foto]'))dialog.close()})}const grande=dialog.querySelector('img'),titulo=dialog.querySelector('p');imagens.forEach(img=>img.addEventListener('click',e=>{e.preventDefault();e.stopPropagation();grande.src=img.currentSrc||img.src;titulo.textContent=img.closest('a')?.querySelector('.strong')?.textContent||'Foto do item';dialog.showModal()}))})();

// Recursos de usabilidade: foco em modais, proteção de formulários, salvamento e confirmação sem caixas nativas.
(()=>{
  let focoAnterior=null,acaoPendente=null;
  const alerta=document.getElementById('dlg-alerta');
  const titulo=alerta?.querySelector('#dlg-alerta-t'),descricao=alerta?.querySelector('#dlg-alerta-d'),confirmar=alerta?.querySelector('[data-alerta-confirmar]'),cancelar=alerta?.querySelector('[data-alerta-cancelar]');
    const abrirAlerta=(opcoes={})=>{
    if(!alerta)return;
      titulo.textContent=opcoes.titulo||'Confirmar ação';descricao.textContent=opcoes.descricao||'';confirmar.textContent=opcoes.textoConfirmar||'Confirmar';cancelar.textContent=opcoes.textoCancelar||'Cancelar';confirmar.classList.toggle('danger',opcoes.perigoso!==false);acaoPendente=opcoes.confirmar||null;
    if(alerta.open)alerta.close();alerta.showModal();confirmar.focus();
  };
  const fecharAlerta=()=>{acaoPendente=null;if(alerta?.open)alerta.close()};
  cancelar?.addEventListener('click',fecharAlerta);
  confirmar?.addEventListener('click',()=>{const acao=acaoPendente;fecharAlerta();acao?.()});
  alerta?.addEventListener('cancel',e=>{e.preventDefault();fecharAlerta()});
  document.querySelectorAll('[data-open]').forEach(botao=>botao.addEventListener('click',()=>{focoAnterior=botao;requestAnimationFrame(()=>{const d=document.getElementById(botao.dataset.open);d?.querySelector('input:not([type=hidden]):not([disabled]),select,textarea,button')?.focus()})}));
  document.querySelectorAll('dialog').forEach(d=>d.addEventListener('close',()=>{if(d!==alerta){focoAnterior?.focus();focoAnterior=null}}));
  document.querySelectorAll('img:not([loading])').forEach(img=>img.loading='lazy');
  const formulariosAlterados=new WeakMap();
  // Filtros/buscas (GET) não guardam dados; e só conta se o valor realmente difere do carregado.
  const valoresForm=form=>new URLSearchParams([...new FormData(form)].filter(([,v])=>typeof v==='string')).toString();
  const valoresIniciais=new WeakMap();
  const formularioPendente=()=>[...document.querySelectorAll('form')].some(form=>formulariosAlterados.get(form)&&(form.method||'get').toLowerCase()!=='get'&&valoresForm(form)!==valoresIniciais.get(form));
  document.querySelectorAll('form').forEach(form=>{
    formulariosAlterados.set(form,false);valoresIniciais.set(form,valoresForm(form));
      // Playwright, preenchimento assistido e componentes customizados podem
      // gerar eventos programáticos. O próprio código de restauração roda antes
      // deste rastreador, portanto todo input/change posterior representa uma
      // alteração que deve ser protegida contra navegação acidental.
      // A restauração automática do sessionStorage dispara `change` de propósito.
      // Só uma interação real do usuário deve marcar o formulário como alterado.
      form.addEventListener('input',e=>{if(e.isTrusted)formulariosAlterados.set(form,true)});
      form.addEventListener('change',e=>{if(e.isTrusted)formulariosAlterados.set(form,true)});
    form.addEventListener('submit',e=>{
      const confirmacao=form.dataset.confirm;
      if(confirmacao&&form.dataset.confirmado!=='true'){
        e.preventDefault();
        const submetedor=e.submitter;
        abrirAlerta({titulo:'Confirmar ação',descricao:confirmacao,textoConfirmar:'Confirmar',perigoso:true,confirmar:()=>{form.dataset.confirmado='true';form.requestSubmit?.(submetedor)}});
        return;
      }
      formulariosAlterados.set(form,false);form.setAttribute('aria-busy','true');form.querySelectorAll('button[type=submit]').forEach(botao=>{botao.disabled=true;botao.dataset.textoOriginal=botao.textContent;botao.textContent='Salvando...'});
    });
    form.addEventListener('reset',()=>formulariosAlterados.set(form,false));
  });
  document.addEventListener('click',e=>{
    const link=e.target.closest('a[href]');
    if(!link||e.defaultPrevented||e.button!==0||e.metaKey||e.ctrlKey||e.shiftKey||e.altKey||link.target==='_blank'||link.hasAttribute('download')||link.closest('#dlg-alerta'))return;
    const destino=new URL(link.href,location.href);
    if(destino.origin!==location.origin||destino.pathname===location.pathname&&destino.search===location.search&&destino.hash)return;
    if(!formularioPendente())return;
    e.preventDefault();
      abrirAlerta({titulo:'Alterações não salvas',descricao:'Você alterou informações nesta tela. Deseja sair sem salvar?',textoCancelar:'Continuar editando',textoConfirmar:'Sair sem salvar',perigoso:true,confirmar:()=>{location.href=destino.href}});
  });
  // Não usamos beforeunload: ele sempre produz a caixa nativa “Sair do site?” do navegador.
  // A preservação de estado da aplicação mantém os campos ao atualizar a página.
})();

// "Ajustar" na linha do modelo já abre o ajuste com aquele modelo selecionado.
document.querySelectorAll('[data-modelo]').forEach(b=>b.addEventListener('click',()=>{const s=document.querySelector('#dlg-saldo [name=modeloId]');if(s)s.value=b.dataset.modelo}));

// Retirada no atendimento: item com número de série pede os números e a quantidade acompanha.
(()=>{const bloco=document.querySelector('[data-series-retirada]');if(!bloco)return;const form=bloco.closest('form'),item=form.querySelector('[name=productId]'),qtd=form.querySelector('[name=quantidade]'),txt=bloco.querySelector('textarea'),disp=bloco.querySelector('[data-series-disp]');
  const contar=()=>{if(!bloco.hidden)qtd.value=txt.value.split(/[\r\n,;]+/).map(s=>s.trim()).filter(Boolean).length||''};
  const atualizar=()=>{const o=item.selectedOptions[0];const serie=o?.dataset.serie==='true';qtd.max=o?.dataset.estoque||'';const un=form.querySelector('[data-qtd-unidade]');if(un)un.textContent=o?.value?'('+(o.dataset.unidade||'')+', máx. '+o.dataset.estoque+')':'';bloco.hidden=!serie;txt.required=serie;qtd.readOnly=serie;if(serie){disp.textContent=o.dataset.disponiveis?'Em estoque: '+o.dataset.disponiveis.split(' ').join(', '):'Nenhum número de série em estoque.';contar()}else{txt.value='';disp.textContent=''}};
  item.addEventListener('change',atualizar);txt.addEventListener('input',contar);atualizar();})();

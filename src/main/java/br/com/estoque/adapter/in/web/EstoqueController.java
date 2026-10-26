package br.com.estoque.adapter.in.web;

import br.com.estoque.application.port.in.*;
import br.com.estoque.domain.catalog.*;
import br.com.estoque.domain.inventory.*;
import br.com.estoque.domain.people.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import br.com.estoque.domain.media.Photo;
import br.com.estoque.adapter.out.persistence.SpringDataServiceTypeRepository;
import org.springframework.web.multipart.MultipartFile;
import java.util.stream.Collectors;

import static br.com.estoque.adapter.in.web.WebActions.*;
import static org.springframework.http.HttpStatus.NOT_FOUND;

/** HTTP adapter: translates web forms into application commands and domain results into view models. */
@Controller
public class EstoqueController {
  private final CreateProductUseCase createProduct; private final GerenciarProdutoUseCase gerenciarProduto; private final GerenciarModeloProdutoUseCase gerenciarModelo; private final AjustarSaldoUseCase ajustarSaldo; private final RegisterStockMovementUseCase registerMovement; private final GetDashboardUseCase dashboard; private final ManageRegistryUseCase registry; private final FieldServiceUseCase fieldService; private final DispatchTechnicianUseCase dispatch; private final PhotoUseCase photos; private final CatalogQuery catalog; private final ReceivingUseCase receiving; private final SpringDataServiceTypeRepository serviceTypes; private final br.com.estoque.adapter.out.persistence.ServicoAuditoria auditoria; private final PosseTecnicoUseCase posses; @org.springframework.beans.factory.annotation.Autowired private br.com.estoque.application.port.in.MovimentarLoteUseCase lote; private final br.com.estoque.adapter.out.persistence.SpringDataUnidadeSerializadaRepository unidades;
  public EstoqueController(CreateProductUseCase createProduct,GerenciarProdutoUseCase gerenciarProduto,GerenciarModeloProdutoUseCase gerenciarModelo,AjustarSaldoUseCase ajustarSaldo,RegisterStockMovementUseCase registerMovement,GetDashboardUseCase dashboard,ManageRegistryUseCase registry,FieldServiceUseCase fieldService,DispatchTechnicianUseCase dispatch,PhotoUseCase photos,CatalogQuery catalog,ReceivingUseCase receiving,SpringDataServiceTypeRepository serviceTypes,br.com.estoque.adapter.out.persistence.ServicoAuditoria auditoria,PosseTecnicoUseCase posses,br.com.estoque.adapter.out.persistence.SpringDataUnidadeSerializadaRepository unidades){this.unidades=unidades;this.createProduct=createProduct;this.gerenciarProduto=gerenciarProduto;this.gerenciarModelo=gerenciarModelo;this.ajustarSaldo=ajustarSaldo;this.registerMovement=registerMovement;this.dashboard=dashboard;this.registry=registry;this.fieldService=fieldService;this.dispatch=dispatch;this.photos=photos;this.catalog=catalog;this.receiving=receiving;this.serviceTypes=serviceTypes;this.auditoria=auditoria;this.posses=posses;}

  @org.springframework.beans.factory.annotation.Autowired private br.com.estoque.adapter.out.persistence.SpringDataFotoUnidadeSerializadaRepository fotosUnidades;
  @GetMapping("/") public String home(Model model){
    var data=dashboard.execute(); Map<Long,ProductView> products=productsById(data.products()); List<CallView> calls=callViews(products);
    model.addAttribute("pagina","painel");
    model.addAttribute("abertos",calls.stream().filter(CallView::aberto).toList());
    model.addAttribute("emPosse",holdings(calls));
    model.addAttribute("repor",products.values().stream().filter(p->p.ativo()&&p.estoqueAtual().compareTo(p.estoqueMinimo())<=0).sorted(Comparator.comparing(ProductView::nome)).toList());
    Map<Long,String> modelos=nomesModelos();
    model.addAttribute("movimentos",data.movements().stream().limit(8).map(m->movementView(m,products.get(m.productId()),modelos)).toList());
    model.addAttribute("totalProdutos",data.activeProducts());model.addAttribute("alertas",data.lowStockProducts());model.addAttribute("entradas",data.entries());model.addAttribute("saidas",data.issues());
    return "painel";
  }
  @GetMapping("/atendimentos") public String calls(Model model){
    Map<Long,ProductView> products=productsById(dashboard.execute().products());
    model.addAttribute("pagina","atendimentos");model.addAttribute("atendimentos",callViews(products));
    model.addAttribute("funcionarios",registry.employees().stream().filter(Employee::active).toList());model.addAttribute("clientes",registry.clients());
    model.addAttribute("produtos",products.values().stream().filter(ProductView::ativo).sorted(Comparator.comparing(ProductView::nome)).toList());model.addAttribute("tiposItem",ItemKind.values());model.addAttribute("tiposAtendimento",serviceTypes.findByAtivoTrueOrderByNomeAsc());
    return "atendimentos";
  }
  @GetMapping("/atendimentos/{id}") public String call(@PathVariable Long id,Model model){
    Map<Long,ProductView> products=productsById(dashboard.execute().products());
    CallView call=callViews(products).stream().filter(c->c.id().equals(id)).findFirst().orElseThrow(()->new ResponseStatusException(NOT_FOUND));
    model.addAttribute("pagina","atendimentos");model.addAttribute("a",call);model.addAttribute("tiposItem",ItemKind.values());model.addAttribute("tiposAtendimento",serviceTypes.findByAtivoTrueOrderByNomeAsc());
    model.addAttribute("fotos",photos.of(new Photo.Owner(Photo.OwnerType.DEVOLUCAO,id))); model.addAttribute("fotosSaida",photos.of(new Photo.Owner(Photo.OwnerType.RETIRADA,id)));
    model.addAttribute("funcionarios",registry.employees().stream().filter(Employee::active).sorted(Comparator.comparing(Employee::name)).toList());
    model.addAttribute("produtos",products.values().stream().filter(ProductView::ativo).sorted(Comparator.comparing(ProductView::nome)).toList());
    return "atendimento";
  }
  @GetMapping("/atendimentos/{id}/retirada") public String withdrawalPage(@PathVariable Long id,Model model){return movementPage(id,model,"retirada");}
  @GetMapping("/atendimentos/{id}/devolucao") public String returnPage(@PathVariable Long id,Model model){return movementPage(id,model,"devolucao");}
  private String movementPage(Long id,Model model,String pagina){
    Map<Long,ProductView> products=productsById(dashboard.execute().products());
    CallView call=callViews(products).stream().filter(c->c.id().equals(id)).findFirst().orElseThrow(()->new ResponseStatusException(NOT_FOUND));
    model.addAttribute("pagina","atendimentos");model.addAttribute("a",call);model.addAttribute("modo",pagina);model.addAttribute("dataAgora",java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")));
    model.addAttribute("tiposItem",ItemKind.values());model.addAttribute("tiposAtendimento",serviceTypes.findByAtivoTrueOrderByNomeAsc());model.addAttribute("fotos",photos.of(new Photo.Owner(pagina.equals("retirada")?Photo.OwnerType.RETIRADA:Photo.OwnerType.DEVOLUCAO,id)));
    model.addAttribute("funcionarios",registry.employees().stream().filter(Employee::active).sorted(Comparator.comparing(Employee::name)).toList());model.addAttribute("produtos",products.values().stream().filter(ProductView::ativo).sorted(Comparator.comparing(ProductView::nome)).toList());
    model.addAttribute("disponiveis",seriesEmEstoque());
    return pagina.equals("retirada")?"atendimento-retirada":"atendimento-devolucao";
  }
  /** Entregas de material a técnicos: o histórico vem das movimentações com documento "Posse #id". */
  @GetMapping("/posses") public String possessions(Model model){var data=dashboard.execute();Map<Long,ProductView> produtos=productsById(data.products());Map<Long,String> modelos=nomesModelos();model.addAttribute("pagina","posses");model.addAttribute("posses",posses.listar().stream().sorted(Comparator.comparing(br.com.estoque.domain.fieldservice.PosseTecnico::id).reversed()).toList());
    model.addAttribute("itensPorId",produtos);model.addAttribute("tecnicos",registry.employees().stream().collect(Collectors.toMap(Employee::id,Employee::name)));
    model.addAttribute("historico",data.movements().stream().filter(m->StockMovement.involvesEmployee(m.reason())&&m.document()!=null&&m.document().startsWith("Posse #")).sorted(Comparator.comparing(StockMovement::occurredAt)).map(m->movementView(m,produtos.get(m.productId()),modelos)).collect(Collectors.groupingBy(MovementView::documento)));model.addAttribute("produtos",produtos.values().stream().filter(ProductView::ativo).sorted(Comparator.comparing(ProductView::nome)).toList());model.addAttribute("funcionarios",registry.employees().stream().filter(Employee::active).sorted(Comparator.comparing(Employee::name)).toList());model.addAttribute("tecnicosAtivos",registry.employees().stream().filter(e->e.active()&&e.tecnico()).sorted(Comparator.comparing(Employee::name)).toList());model.addAttribute("atendimentos",callViews(produtos).stream().filter(CallView::aberto).toList());return "posses";}
  @PostMapping("/posses") public String createPossession(@ModelAttribute PosseForm form,RedirectAttributes flash){List<PosseTecnicoUseCase.Item> itens=new ArrayList<>();if(form.productIds()!=null)for(int i=0;i<form.productIds().size();i++)itens.add(new PosseTecnicoUseCase.Item(form.productIds().get(i),form.quantidades()!=null&&i<form.quantidades().size()?form.quantidades().get(i):null));return run(flash,"/posses","Posse criada e saída registrada.",()->posses.criar(form.tecnicoId(),form.dataSaida(),form.horaSaida(),form.observacao(),itens,form.responsavel()));}
  @PostMapping("/posses/{id}/devolver") public String returnPossession(@PathVariable Long id,@RequestParam Long productId,@RequestParam BigDecimal quantidade,@RequestParam String responsavel,RedirectAttributes flash){return run(flash,"/posses","Devolução da posse registrada.",()->posses.devolver(id,productId,quantidade,responsavel));}
  @PostMapping("/posses/{id}/relacionar") public String linkPossession(@PathVariable Long id,@RequestParam Long productId,@RequestParam Long atendimentoId,@RequestParam BigDecimal quantidade,RedirectAttributes flash){return run(flash,"/posses","Item relacionado ao atendimento.",()->posses.relacionar(id,productId,atendimentoId,quantidade));}
  @GetMapping("/estoque") public String stock(Model model){
    model.addAttribute("pagina","estoque");model.addAttribute("produtos",dashboard.execute().products().stream().map(EstoqueController::view).sorted(Comparator.comparing(ProductView::nome)).toList());
    model.addAttribute("fotosPrincipais",photos.primaryIds(Photo.OwnerType.ITEM));model.addAttribute("fabricantes",catalog.manufacturers());
    model.addAttribute("categorias",catalog.products().stream().map(Product::category).filter(Objects::nonNull).map(String::trim).filter(c->!c.isEmpty()).distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList());
    return "estoque";
  }
  @GetMapping("/estoque/{id}") public String item(@PathVariable Long id,Model model){
    var data=dashboard.execute(); Map<Long,ProductView> products=productsById(data.products());
    ProductView p=Optional.ofNullable(products.get(id)).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
    model.addAttribute("pagina","estoque");model.addAttribute("p",p);
    Map<Long,String> modelos=nomesModelos();
    model.addAttribute("movimentos",data.movements().stream().filter(m->m.productId().equals(id)).limit(30).map(m->movementView(m,p,modelos)).toList());
    model.addAttribute("fotos",photos.of(new Photo.Owner(Photo.OwnerType.ITEM,id)));
    model.addAttribute("fabricantes",catalog.manufacturers());
    model.addAttribute("tiposItem",ItemKind.values());
    model.addAttribute("modelos",gerenciarModelo.listar(id));
    var unidadesDoProduto=unidades.findByProdutoIdOrderByNumeroSerieAsc(id);
    model.addAttribute("unidades",unidadesDoProduto);
    model.addAttribute("fotosPorUnidade",unidadesDoProduto.stream().collect(Collectors.toMap(br.com.estoque.adapter.out.persistence.UnidadeSerializadaJpaEntity::getId,u->fotosUnidades.findByUnidadeIdOrderByEnviadaEmDesc(u.getId()))));
    model.addAttribute("funcionarios",registry.employees().stream().filter(Employee::active).map(Employee::name).sorted().toList());
    return "item";
  }
  @org.springframework.beans.factory.annotation.Autowired private br.com.estoque.application.port.out.StockMovementRepositoryPort movimentosRepo;
  @GetMapping("/movimentos") public String movementsPage(@RequestParam(defaultValue="0") int offset,Model model){
    var data=dashboard.execute(); Map<Long,ProductView> products=productsById(data.products());
    Map<Long,String> modelos=nomesModelos();
    var paginaMovimentos=movimentosRepo.findRecent(20,Math.max(0,offset));
    model.addAttribute("pagina","movimentos");model.addAttribute("movimentos",paginaMovimentos.stream().map(m->movementView(m,products.get(m.productId()),modelos)).toList());
    model.addAttribute("offsetAtual",Math.max(0,offset));model.addAttribute("proximoOffset",Math.max(0,offset)+paginaMovimentos.size());model.addAttribute("temMaisMovimentos",paginaMovimentos.size()==20);
    model.addAttribute("produtos",products.values().stream().filter(ProductView::ativo).sorted(Comparator.comparing(ProductView::nome)).toList());
    model.addAttribute("motivos",Arrays.stream(MovementReason.values()).filter(r->r!=MovementReason.LEGADO&&r!=MovementReason.TRANSFERENCIA&&r!=MovementReason.REPOSICAO_FORNECEDOR&&!StockMovement.involvesEmployee(r)).toList());
    model.addAttribute("todosMotivos",MovementReason.values());
    model.addAttribute("funcionarios",registry.employees().stream().filter(Employee::active).map(Employee::name).sorted().toList());
    model.addAttribute("clientes",registry.clients().stream().map(Client::name).sorted().toList());
    model.addAttribute("fornecedores",receiving.suppliers().stream().map(s->s.name()).sorted().toList());
    // Origens/destinos que já aparecem no histórico: base do filtro "saídas para o cliente X".
    model.addAttribute("locais",data.movements().stream().map(StockMovement::originDestination).filter(Objects::nonNull).map(String::trim).filter(s->!s.isEmpty()).distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList());
    return "movimentos";
  }
  @GetMapping("/funcionarios") public String employees(Model model){
    List<CallView> calls=callViews(productsById(dashboard.execute().products()));
    model.addAttribute("pagina","funcionarios");model.addAttribute("funcionarios",registry.employees().stream().map(e->employeeView(e,calls)).sorted(Comparator.comparing(EmployeeView::nome)).toList());
    return "funcionarios";
  }
  @GetMapping("/clientes") public String clients(Model model){
    model.addAttribute("pagina","clientes");model.addAttribute("clientes",registry.clients().stream().sorted(Comparator.comparing(Client::name)).toList());
    return "clientes";
  }

  @org.springframework.beans.factory.annotation.Autowired private org.springframework.transaction.support.TransactionTemplate tx;
  @GetMapping("/produtos/novo") public String newProductPage(Model model){model.addAttribute("pagina","estoque");model.addAttribute("fabricantes",catalog.manufacturers());model.addAttribute("funcionarios",registry.employees().stream().filter(Employee::active).map(Employee::name).sorted().toList());return "produto-novo";}
  /** Cadastro e saldo inicial (com séries) numa só transação: se a entrada falhar, o item também não fica cadastrado. */
  @PostMapping("/produtos/novo") public String createProductWithStock(@ModelAttribute ProductForm form,@RequestParam(required=false) BigDecimal quantidade,@RequestParam(required=false) String custo,@RequestParam(required=false) String series,@RequestParam(required=false) String responsavel,@RequestParam java.time.LocalDate data,@RequestParam java.time.LocalTime hora,@RequestParam(defaultValue="false") boolean continuar,RedirectAttributes flash){
    Long[] id=new Long[1];
    String r=run(flash,"/estoque","Item cadastrado.",()->tx.execute(st->{Product p=createProduct.execute(new CreateProductUseCase.Command(form.codigo(),form.nome(),form.categoria(),form.unidade(),form.estoqueMinimo(),form.tipoItem(),Boolean.TRUE.equals(form.controlaSerie()),form.fabricante()));id[0]=p.id();
      if(quantidade!=null&&quantidade.signum()>0)lote.executar(new br.com.estoque.application.port.in.MovimentarLoteUseCase.Command(MovementType.ENTRADA,MovementReason.AJUSTE_MANUAL,java.time.LocalDateTime.of(data,hora),responsavel,null,null,"Saldo inicial no cadastro",List.of(new br.com.estoque.application.port.in.MovimentarLoteUseCase.Linha(p.id(),null,quantidade,custo==null||custo.isBlank()?null:new BigDecimal(custo.replace(",",".")),series==null||series.isBlank()?List.of():java.util.Arrays.asList(series.split("[\r\n,;]+"))))));
      return p;}));
    if(flash.getFlashAttributes().containsKey("erro"))return "redirect:/produtos/novo";
    return continuar?"redirect:/produtos/novo":"redirect:/estoque/"+id[0];
  }
  @PostMapping("/produtos") public String createProduct(@ModelAttribute ProductForm form,RedirectAttributes flash){
    return run(flash,"/estoque","Item cadastrado.",()->createProduct.execute(new CreateProductUseCase.Command(form.codigo(),form.nome(),form.categoria(),form.unidade(),form.estoqueMinimo(),form.tipoItem(),Boolean.TRUE.equals(form.controlaSerie()),form.fabricante())));
  }
  @PostMapping("/produtos/{id}") public String updateProduct(@PathVariable Long id,@ModelAttribute ProductForm form,jakarta.servlet.http.HttpSession sessao,RedirectAttributes flash){
    return run(flash,"/estoque/"+id,"Cadastro do item atualizado.",()->{var antigo=dashboard.execute().products().stream().filter(p->p.id().equals(id)).findFirst().orElseThrow();Long usuario=(Long)sessao.getAttribute("usuarioId");auditoria.registrar(usuario,"produto",id,"codigo",antigo.sku(),form.codigo());auditoria.registrar(usuario,"produto",id,"nome",antigo.name(),form.nome());auditoria.registrar(usuario,"produto",id,"categoria",antigo.category(),form.categoria());auditoria.registrar(usuario,"produto",id,"unidade",antigo.unit(),form.unidade());auditoria.registrar(usuario,"produto",id,"estoque_minimo",antigo.minimumStock().toString(),String.valueOf(form.estoqueMinimo()));auditoria.registrar(usuario,"produto",id,"tipo_item",antigo.kind().name(),String.valueOf(form.tipoItem()));auditoria.registrar(usuario,"produto",id,"controla_serie",String.valueOf(antigo.serialized()),String.valueOf(Boolean.TRUE.equals(form.controlaSerie())));return gerenciarProduto.atualizar(id,new GerenciarProdutoUseCase.Dados(form.codigo(),form.nome(),form.categoria(),form.unidade(),form.estoqueMinimo(),form.tipoItem(),Boolean.TRUE.equals(form.controlaSerie()),form.fabricante()));});
  }
  @PostMapping("/produtos/{id}/desativar") public String deactivateProduct(@PathVariable Long id,jakarta.servlet.http.HttpSession sessao,RedirectAttributes flash){return run(flash,"/estoque/"+id,"Item desativado. O histórico foi preservado.",()->{auditoria.registrar((Long)sessao.getAttribute("usuarioId"),"produto",id,"ativo","true","false");return gerenciarProduto.desativar(id);});}
  @PostMapping("/produtos/{id}/reativar") public String activateProduct(@PathVariable Long id,jakarta.servlet.http.HttpSession sessao,RedirectAttributes flash){return run(flash,"/estoque/"+id,"Item reativado.",()->{auditoria.registrar((Long)sessao.getAttribute("usuarioId"),"produto",id,"ativo","false","true");return gerenciarProduto.reativar(id);});}
  @PostMapping("/produtos/{produtoId}/modelos") public String createModel(@PathVariable Long produtoId,@RequestParam String nome,@RequestParam(required=false) String descricao,RedirectAttributes flash){return run(flash,"/estoque/"+produtoId,"Modelo cadastrado.",()->gerenciarModelo.criar(produtoId,nome,descricao));}
  @PostMapping("/modelos/{id}") public String updateModel(@PathVariable Long id,@RequestParam Long produtoId,@RequestParam String nome,@RequestParam(required=false) String descricao,RedirectAttributes flash){return run(flash,"/estoque/"+produtoId,"Modelo atualizado.",()->gerenciarModelo.atualizar(id,nome,descricao));}
  @PostMapping("/estoque/{id}/saldo") public String adjustBalance(@PathVariable Long id,@ModelAttribute SaldoForm form,jakarta.servlet.http.HttpSession sessao,RedirectAttributes flash){return run(flash,"/estoque/"+id,"Saldo ajustado e movimento registrado.",()->{var produto=dashboard.execute().products().stream().filter(p->p.id().equals(id)).findFirst().orElseThrow();var modelos=gerenciarModelo.listar(id);var anterior=form.modeloId()==null?produto.stockOnHand():modelos.stream().filter(m->m.id().equals(form.modeloId())).findFirst().orElseThrow().estoqueAtual();Long usuario=(Long)sessao.getAttribute("usuarioId");auditoria.registrar(usuario,form.modeloId()==null?"produto":"modelo_produto",form.modeloId()==null?id:form.modeloId(),"estoque_atual",anterior.toString(),String.valueOf(form.saldoDesejado()));return ajustarSaldo.ajustar(new AjustarSaldoUseCase.Command(id,form.modeloId(),form.saldoDesejado(),form.data(),form.hora(),form.responsavel(),form.observacao()));});}
  @GetMapping("/movimentos/lote") public String lotePage(@RequestParam(defaultValue="SAIDA") MovementType tipo,Model model){
    model.addAttribute("pagina",tipo==MovementType.SAIDA?"lote":"movimentos");model.addAttribute("tipo",tipo);model.addAttribute("fabricantes",catalog.manufacturers());
    model.addAttribute("produtos",dashboard.execute().products().stream().filter(Product::active).map(EstoqueController::view).sorted(java.util.Comparator.comparing(ProductView::nome)).toList());
    model.addAttribute("motivos",java.util.Arrays.stream(MovementReason.values()).filter(m->m!=MovementReason.LEGADO&&!StockMovement.involvesEmployee(m)).toList());
    model.addAttribute("funcionarios",registry.employees().stream().filter(Employee::active).map(Employee::name).sorted().toList());
    model.addAttribute("modelos",gerenciarModelo.listarTodos());model.addAttribute("disponiveis",seriesEmEstoque());
    return "movimento-lote";
  }
  @PostMapping("/movimentos/lote") public String registrarLote(@RequestParam MovementType tipo,@RequestParam MovementReason motivo,@RequestParam java.time.LocalDate data,@RequestParam java.time.LocalTime hora,@RequestParam String responsavel,@RequestParam(required=false) String origemDestino,@RequestParam(required=false) String documento,@RequestParam(required=false) String observacao,
      @RequestParam(name="produtoId",required=false) java.util.List<Long> produtoIds,@RequestParam(name="quantidade",required=false) java.util.List<BigDecimal> quantidades,@RequestParam(name="modeloId",required=false) java.util.List<String> modeloIds,@RequestParam(name="custo",required=false) java.util.List<String> custos,@RequestParam(name="series",required=false) java.util.List<String> series,RedirectAttributes flash){
    var linhas=new java.util.ArrayList<br.com.estoque.application.port.in.MovimentarLoteUseCase.Linha>();
    for(int i=0;produtoIds!=null&&i<produtoIds.size();i++)linhas.add(new br.com.estoque.application.port.in.MovimentarLoteUseCase.Linha(produtoIds.get(i),valor(modeloIds,i)==null?null:Long.valueOf(valor(modeloIds,i)),quantidades!=null&&i<quantidades.size()?quantidades.get(i):null,valor(custos,i)==null?null:new BigDecimal(valor(custos,i).replace(",",".")),series!=null&&i<series.size()&&series.get(i)!=null?java.util.Arrays.asList(series.get(i).split("[\r\n,;]+")):java.util.List.of()));
    String ok=(tipo==MovementType.ENTRADA?"Recebimento":"Saída")+" registrada com "+linhas.stream().filter(l->l.produtoId()!=null).count()+" item(ns).";
    String r=run(flash,"/movimentos",ok,()->lote.executar(new br.com.estoque.application.port.in.MovimentarLoteUseCase.Command(tipo,motivo,java.time.LocalDateTime.of(data,hora),responsavel,origemDestino,documento,observacao,linhas)));
    return flash.getFlashAttributes().containsKey("erro")?"redirect:/movimentos/lote?tipo="+tipo:r;
  }
  /** Números de série em estoque por item, separados por espaço (para a tela sugerir). */
  private Map<Long,String> seriesEmEstoque(){return unidades.findAll().stream().filter(u->"EM_ESTOQUE".equals(u.getSituacao())).collect(Collectors.groupingBy(u->u.getProdutoId(),Collectors.mapping(u->u.getNumeroSerie(),Collectors.joining(" "))));}
  /** Campos vazios de linhas paralelas chegam como "": tratados como não informados. */
  private static String valor(java.util.List<String> l,int i){return l==null||i>=l.size()||l.get(i)==null||l.get(i).isBlank()?null:l.get(i).trim();}
  @PostMapping("/movimentos") public String registerMovement(@ModelAttribute MovementForm form,RedirectAttributes flash){
    return run(flash,"/movimentos","Movimento registrado e saldo atualizado.",()->registerMovement.execute(new RegisterStockMovementUseCase.Command(form.productId(),form.type(),form.reason(),form.quantity(),form.responsible(),null,form.originDestination(),form.document(),form.note(),form.type()==MovementType.ENTRADA?form.condicao():null)));
  }
  @PostMapping("/funcionarios") public String createEmployee(@RequestParam String nome,@RequestParam(required=false) String telefone,@RequestParam(defaultValue="false") boolean tecnico,RedirectAttributes flash){return run(flash,"/funcionarios","Funcionário cadastrado.",()->registry.createEmployee(nome,telefone,tecnico));}
  @PostMapping("/funcionarios/{id}/tecnico") public String toggleTechnician(@PathVariable Long id,RedirectAttributes flash){return run(flash,"/funcionarios","Função atualizada.",()->registry.alternarTecnico(id));}
  @PostMapping("/clientes") public String createClient(@RequestParam String nome,@RequestParam(required=false) String documento,@RequestParam(required=false) String endereco,@RequestParam(required=false) String telefone,RedirectAttributes flash){return run(flash,"/clientes","Cliente cadastrado.",()->registry.createClient(nome,documento,endereco,telefone));}
  @PostMapping("/tipos-atendimento") public String createServiceType(@RequestParam String nome,jakarta.servlet.http.HttpSession sessao,RedirectAttributes flash){return run(flash,"/atendimentos","Tipo de atendimento cadastrado.",()->{var salvo=serviceTypes.save(new br.com.estoque.adapter.out.persistence.ServiceTypeJpaEntity(nome));auditoria.registrar((Long)sessao.getAttribute("usuarioId"),"tipo_atendimento",salvo.getId(),"nome",null,nome);return salvo;});}
  @GetMapping("/tipos-atendimento") public String serviceTypes(Model model){model.addAttribute("pagina","tipos-atendimento");model.addAttribute("tipos",serviceTypes.findByAtivoTrueOrderByNomeAsc());return "tipos-atendimento";}
  @PostMapping("/tipos-atendimento/{id}") public String updateServiceType(@PathVariable Long id,@RequestParam String nome,jakarta.servlet.http.HttpSession sessao,RedirectAttributes flash){return run(flash,"/tipos-atendimento","Tipo atualizado.",()->{var antigo=serviceTypes.findById(id).orElseThrow();auditoria.registrar((Long)sessao.getAttribute("usuarioId"),"tipo_atendimento",id,"nome",antigo.getNome(),nome);return serviceTypes.save(new br.com.estoque.adapter.out.persistence.ServiceTypeJpaEntity(id,nome));});}
  @PostMapping("/tipos-atendimento/{id}/excluir") public String deleteServiceType(@PathVariable Long id,jakarta.servlet.http.HttpSession sessao,RedirectAttributes flash){return run(flash,"/tipos-atendimento","Tipo excluído.",()->{var antigo=serviceTypes.findById(id).orElseThrow();auditoria.registrar((Long)sessao.getAttribute("usuarioId"),"tipo_atendimento",id,"ativo",antigo.getNome(),"excluído");serviceTypes.deleteById(id);return null;});}
  @PostMapping("/clientes/{id}") public String updateClient(@PathVariable Long id,@RequestParam String nome,@RequestParam(required=false) String documento,@RequestParam(required=false) String endereco,@RequestParam(required=false) String telefone,RedirectAttributes flash){return run(flash,"/clientes","Cliente atualizado.",()->registry.updateClient(id,nome,documento,endereco,telefone));}
  @PostMapping("/clientes/{id}/excluir") public String deleteClient(@PathVariable Long id,RedirectAttributes flash){return run(flash,"/clientes","Cliente excluído.",()->{registry.deleteClient(id);return null;});}
  /** Linhas do formulário chegam como listas paralelas (itemId[i], quantidade[i]); linhas sem item são ignoradas. */
  @PostMapping("/atendimentos") public String openCall(@RequestParam(name="funcionarioId",required=false) List<Long> funcionarioIds,@RequestParam(required=false) Long clienteId,@RequestParam(required=false) String tipo,@RequestParam(required=false) java.time.LocalDate dataAtendimento,@RequestParam(required=false) String descricao,
                                                       @RequestParam(name="responsavel",required=false) List<String> responsaveis,@RequestParam(name="itemId",required=false) List<Long> itemIds,@RequestParam(name="quantidade",required=false) List<BigDecimal> quantities,@RequestParam(name="foto",required=false) List<MultipartFile> fotos,RedirectAttributes flash){
    List<DispatchTechnicianUseCase.Item> items=new ArrayList<>();
    for(int i=0;itemIds!=null&&i<itemIds.size();i++) if(itemIds.get(i)!=null) items.add(new DispatchTechnicianUseCase.Item(itemIds.get(i),quantities!=null&&i<quantities.size()?quantities.get(i):null));
    try{String responsavel=responsaveis==null?"":responsaveis.stream().filter(Objects::nonNull).filter(s->!s.isBlank()).collect(Collectors.joining(", "));var call=dispatch.dispatch(new DispatchTechnicianUseCase.Command(funcionarioIds==null?List.of():funcionarioIds.stream().filter(Objects::nonNull).toList(),clienteId,dataAtendimento,tipo,descricao,responsavel,items));
      for(int i=0;i<items.size()&&fotos!=null&&i<fotos.size();i++){byte[] b=bytes(fotos.get(i));if(b!=null)photos.upload(new Photo.Owner(Photo.OwnerType.RETIRADA,new br.com.estoque.domain.fieldservice.ReferenciaFotoItemAtendimento(call.id(),items.get(i).productId()).idDonoArmazenamento()),b,"Saída: item "+items.get(i).productId(),responsavel);}
      flash.addFlashAttribute("sucesso",items.isEmpty()?"Atendimento aberto.":"Saída registrada: "+items.size()+(items.size()==1?" item":" itens")+" com o técnico.");return "redirect:/atendimentos/"+call.id();}
    catch(IllegalArgumentException|InsufficientStockException|ProductNotFoundException e){flash.addFlashAttribute("erro",e.getMessage());return "redirect:/atendimentos";}
  }
  /** Foto opcional do estado do item na saída; se só a foto falhar, a retirada continua registrada. */
  @PostMapping("/atendimentos/{id}/retirar") public String withdraw(@PathVariable Long id,@ModelAttribute ItemForm f,@RequestParam(required=false) MultipartFile foto,RedirectAttributes flash){
    String target=run(flash,"/atendimentos/"+id,"Retirada registrada.",()->fieldService.withdraw(id,f.productId(),f.quantidade(),f.responsavel(),f.tecnicoId(),f.ocorridoEm(),f.listaSeries()));
    byte[] content=bytes(foto);
    if(content!=null&&!flash.getFlashAttributes().containsKey("erro")){
      String item=dashboard.execute().products().stream().filter(p->p.id().equals(f.productId())).map(Product::name).findFirst().orElse("item");
      try{photos.upload(new Photo.Owner(Photo.OwnerType.RETIRADA,new br.com.estoque.domain.fieldservice.ReferenciaFotoItemAtendimento(id,f.productId()).idDonoArmazenamento()),content,"Saída: "+item,f.responsavel());flash.addFlashAttribute("sucesso","Retirada registrada com foto.");}
      catch(IllegalArgumentException e){flash.addFlashAttribute("erro","Retirada registrada, mas a foto não foi salva: "+e.getMessage());}
    }
    return target;
  }
  /** Foto opcional do estado do item na volta; se só a foto falhar, a devolução continua registrada. */
  @PostMapping("/atendimentos/{id}/devolver") public String giveBack(@PathVariable Long id,@ModelAttribute ItemForm f,@RequestParam(required=false) MultipartFile foto,RedirectAttributes flash){
    String target=run(flash,"/atendimentos/"+id,"Devolução registrada.",()->fieldService.giveBack(id,f.productId(),f.quantidade(),f.responsavel(),f.tecnicoId(),Boolean.TRUE.equals(f.defeito())?ItemCondition.DEFEITO:null,f.ocorridoEm(),f.listaSeries()));
    byte[] content=bytes(foto);
    if(content!=null&&!flash.getFlashAttributes().containsKey("erro")){
      String item=dashboard.execute().products().stream().filter(p->p.id().equals(f.productId())).map(Product::name).findFirst().orElse("item");
      try{photos.upload(new Photo.Owner(Photo.OwnerType.DEVOLUCAO,new br.com.estoque.domain.fieldservice.ReferenciaFotoItemAtendimento(id,f.productId()).idDonoArmazenamento()),content,"Devolução: "+item,f.responsavel());flash.addFlashAttribute("sucesso","Devolução registrada com foto.");}
      catch(IllegalArgumentException e){flash.addFlashAttribute("erro","Devolução registrada, mas a foto não foi salva: "+e.getMessage());}
    }
    return target;
  }
  @PostMapping("/atendimentos/{id}/editar-devolucao") public String editReturn(@PathVariable Long id,@ModelAttribute ItemForm f,jakarta.servlet.http.HttpSession sessao,RedirectAttributes flash){return run(flash,"/atendimentos/"+id,"Devolução atualizada.",()->{var antigo=fieldService.all().stream().filter(x->x.id().equals(id)).findFirst().orElseThrow().items().stream().filter(x->x.productId().equals(f.productId())).findFirst().orElseThrow();BigDecimal nova=Boolean.TRUE.equals(f.desfazer())?BigDecimal.ZERO:f.quantidade();auditoria.registrar((Long)sessao.getAttribute("usuarioId"),"atendimento_item",id,"devolvido:"+f.productId(),antigo.returned().toString(),nova.toString());return fieldService.editarDevolucao(id,f.productId(),nova,f.responsavel(),Boolean.TRUE.equals(f.defeito())?ItemCondition.DEFEITO:null);});}
  @PostMapping("/atendimentos/{id}/usar") public String use(@PathVariable Long id,@ModelAttribute ItemForm f,RedirectAttributes flash){return run(flash,"/atendimentos/"+id,"Uso no cliente registrado.",()->fieldService.use(id,f.productId(),f.quantidade(),f.tecnicoId()));}
  @PostMapping("/atendimentos/{id}/encerrar") public String close(@PathVariable Long id,RedirectAttributes flash){return run(flash,"/atendimentos/"+id,"Atendimento encerrado.",()->fieldService.close(id));}
  @PostMapping("/atendimentos/{id}/reabrir") public String reopen(@PathVariable Long id,RedirectAttributes flash){return run(flash,"/atendimentos/"+id,"Atendimento reaberto para correção.",()->fieldService.reopen(id));}
  @PostMapping("/atendimentos/{id}/editar-dados") public String editCallData(@PathVariable Long id,@RequestParam java.time.LocalDate dataAtendimento,@RequestParam String tipo,jakarta.servlet.http.HttpSession sessao,RedirectAttributes flash){return run(flash,"/atendimentos/"+id,"Dados do atendimento atualizados.",()->{var antigo=fieldService.all().stream().filter(x->x.id().equals(id)).findFirst().orElseThrow();Long usuario=(Long)sessao.getAttribute("usuarioId");auditoria.registrar(usuario,"atendimento",id,"data_atendimento",antigo.dataAtendimento().toString(),dataAtendimento.toString());auditoria.registrar(usuario,"atendimento",id,"tipo",antigo.tipo(),tipo);return fieldService.editarDados(id,dataAtendimento,tipo);});}

  @PostMapping("/api/produtos") @ResponseBody public org.springframework.http.ResponseEntity<?> createProductApi(@ModelAttribute ProductForm form){try{return org.springframework.http.ResponseEntity.ok(view(createProduct.execute(new CreateProductUseCase.Command(form.codigo(),form.nome(),form.categoria(),form.unidade(),form.estoqueMinimo(),form.tipoItem(),Boolean.TRUE.equals(form.controlaSerie()),form.fabricante()))));}catch(RuntimeException e){return org.springframework.http.ResponseEntity.badRequest().contentType(org.springframework.http.MediaType.TEXT_PLAIN).body(e.getMessage());}}
  @GetMapping("/api/produtos") @ResponseBody public List<ProductView> products(){return dashboard.execute().products().stream().map(EstoqueController::view).toList();}
  @GetMapping("/api/movimentos") @ResponseBody public List<MovementView> movements(){var data=dashboard.execute();Map<Long,ProductView> byId=productsById(data.products());return data.movements().stream().limit(20).map(m->movementView(m,byId.get(m.productId()),nomesModelos())).toList();}
  @GetMapping("/api/atendimentos") @ResponseBody public List<CallView> callsApi(){return callViews(productsById(dashboard.execute().products()));}

  private static Map<Long,ProductView> productsById(List<Product> products){return products.stream().map(EstoqueController::view).collect(Collectors.toMap(ProductView::id,Function.identity()));}
  private List<CallView> callViews(Map<Long,ProductView> products){
    Map<Long,Employee> employees=registry.employees().stream().collect(Collectors.toMap(Employee::id,Function.identity()));
    Map<Long,Client> clients=registry.clients().stream().collect(Collectors.toMap(Client::id,Function.identity()));
    return fieldService.all().stream().map(c->new CallView(c.id(),employees.get(c.employeeId()),c.employeeIds().stream().map(employees::get).filter(Objects::nonNull).toList(),clients.get(c.clientId()),c.tipo(),c.dataAtendimento(),c.description(),c.openedAt(),c.closedAt(),c.isOpen(),
      c.items().stream().map(i->{var dono=new br.com.estoque.domain.fieldservice.ReferenciaFotoItemAtendimento(c.id(),i.productId()).idDonoArmazenamento();return new CallItemView(products.get(i.productId()),i.assignedEmployeeId()==null?null:employees.get(i.assignedEmployeeId()),i.withdrawn(),i.returned(),i.used(),i.pending(),photos.of(new Photo.Owner(Photo.OwnerType.RETIRADA,dono)),photos.of(new Photo.Owner(Photo.OwnerType.DEVOLUCAO,dono)));}).toList())).toList();
  }
  private static List<HoldingView> holdings(List<CallView> calls){return calls.stream().flatMap(c->c.itens().stream().filter(i->i.pendente().signum()>0).map(i->new HoldingView(c,i))).toList();}
  private static EmployeeView employeeView(Employee e,List<CallView> calls){
    List<CallView> open=calls.stream().filter(c->c.aberto()&&c.temTecnico(e.id())).toList(); // calls already newest first
    return new EmployeeView(e.id(),e.name(),e.phone(),e.active(),e.tecnico(),open.isEmpty()?null:open.get(0),holdings(calls.stream().filter(c->c.temTecnico(e.id())).toList()));
  }
  private static ProductView view(Product p){return new ProductView(p.id(),p.sku(),p.name(),p.category(),p.unit(),p.stockOnHand(),p.minimumStock(),p.active(),p.kind(),p.serialized(),p.averageCost(),p.manufacturer()==null?null:p.manufacturer().name());}
  private Map<Long,String> nomesModelos(){return gerenciarModelo.listarTodos().stream().collect(Collectors.toMap(ModeloProduto::id,ModeloProduto::nome,(a,b)->a));}
  private static MovementView movementView(StockMovement m,ProductView p,Map<Long,String> modelos){Long atendimento=null;if(m.document()!=null&&m.document().startsWith("Atendimento #")){try{atendimento=Long.valueOf(m.document().substring("Atendimento #".length()).trim());}catch(NumberFormatException ignored){}}return new MovementView(m.id(),m.type(),m.reason(),m.quantity(),m.responsible(),m.employee(),m.originDestination(),m.document(),m.note(),m.occurredAt(),m.condition(),p,m.modeloId()==null?null:modelos.get(m.modeloId()),atendimento);}
  public record ProductForm(String codigo,String nome,String categoria,String unidade,BigDecimal estoqueMinimo,ItemKind tipoItem,Boolean controlaSerie,String fabricante){}
  public record MovementForm(Long productId,MovementType type,MovementReason reason,BigDecimal quantity,String responsible,String originDestination,String document,String note,ItemCondition condicao){}
  public record PosseForm(Long tecnicoId,java.time.LocalDate dataSaida,java.time.LocalTime horaSaida,String observacao,String responsavel,List<Long> productIds,List<BigDecimal> quantidades){}
  public record SaldoForm(Long modeloId,BigDecimal saldoDesejado,java.time.LocalDate data,java.time.LocalTime hora,String responsavel,String observacao){}
  public record ItemForm(Long productId,BigDecimal quantidade,String responsavel,Boolean defeito,Boolean desfazer,LocalDateTime ocorridoEm,String dataRetirada,String horaRetirada,String dataDevolucao,String horaDevolucao,Long tecnicoId,String series){
    java.util.List<String> listaSeries(){return series==null?java.util.List.of():java.util.Arrays.asList(series.split("[\r\n,;]+"));}
    public LocalDateTime ocorridoEm(){
      if(ocorridoEm!=null)return ocorridoEm;
      String data=dataRetirada!=null?dataRetirada:dataDevolucao; String hora=horaRetirada!=null?horaRetirada:horaDevolucao;
      if(data==null||data.isBlank()||hora==null||hora.isBlank())return LocalDateTime.now();
      return LocalDateTime.of(java.time.LocalDate.parse(data),java.time.LocalTime.parse(hora));
    }
  }
  public record ProductView(Long id,String codigo,String nome,String categoria,String unidade,BigDecimal estoqueAtual,BigDecimal estoqueMinimo,boolean ativo,ItemKind tipoItem,boolean controlaSerie,BigDecimal custoMedio,String fabricante){
    /** Nome usado nas listas de seleção: "ID FACE — CONTROL ID". */
    public String nomeCompleto(){return fabricante==null?nome:nome+" — "+fabricante;}
    public boolean repor(){return estoqueAtual.compareTo(estoqueMinimo)<=0;}
  }
  public record MovementView(Long id,MovementType tipo,MovementReason motivo,BigDecimal quantidade,String responsavel,String funcionario,String origemDestino,String documento,String observacao,LocalDateTime realizadoEm,ItemCondition condicao,ProductView produto,String modelo,Long atendimentoId){}
  public record EmployeeView(Long id,String nome,String telefone,boolean ativo,boolean tecnico,CallView atendimentoAtual,List<HoldingView> emPosse){}
  public record CallItemView(ProductView produto,Employee responsavelPosse,BigDecimal retirado,BigDecimal devolvido,BigDecimal usado,BigDecimal pendente,List<Photo> fotosSaida,List<Photo> fotosDevolucao){}
  public record CallView(Long id,Employee funcionario,List<Employee> equipe,Client cliente,String tipo,java.time.LocalDate dataAtendimento,String descricao,LocalDateTime abertoEm,LocalDateTime encerradoEm,boolean aberto,List<CallItemView> itens){
    public BigDecimal pendente(){return itens.stream().map(CallItemView::pendente).reduce(BigDecimal.ZERO,BigDecimal::add);}
    /** "Arthur, Bruno e Carla" */
    public String nomes(){List<String> n=equipe.stream().map(Employee::name).toList();return n.size()<2?String.join("",n):String.join(", ",n.subList(0,n.size()-1))+" e "+n.get(n.size()-1);}
    public boolean temTecnico(Long id){return equipe.stream().anyMatch(e->e.id().equals(id));}
  }
  public record HoldingView(CallView atendimento,CallItemView item){}
}

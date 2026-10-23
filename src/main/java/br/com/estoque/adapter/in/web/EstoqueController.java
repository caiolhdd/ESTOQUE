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
import org.springframework.web.multipart.MultipartFile;
import java.util.stream.Collectors;

import static br.com.estoque.adapter.in.web.WebActions.*;
import static org.springframework.http.HttpStatus.NOT_FOUND;

/** HTTP adapter: translates web forms into application commands and domain results into view models. */
@Controller
public class EstoqueController {
  private final CreateProductUseCase createProduct; private final RegisterStockMovementUseCase registerMovement; private final GetDashboardUseCase dashboard; private final ManageRegistryUseCase registry; private final FieldServiceUseCase fieldService; private final DispatchTechnicianUseCase dispatch; private final PhotoUseCase photos; private final CatalogQuery catalog; private final ReceivingUseCase receiving;
  public EstoqueController(CreateProductUseCase createProduct,RegisterStockMovementUseCase registerMovement,GetDashboardUseCase dashboard,ManageRegistryUseCase registry,FieldServiceUseCase fieldService,DispatchTechnicianUseCase dispatch,PhotoUseCase photos,CatalogQuery catalog,ReceivingUseCase receiving){this.createProduct=createProduct;this.registerMovement=registerMovement;this.dashboard=dashboard;this.registry=registry;this.fieldService=fieldService;this.dispatch=dispatch;this.photos=photos;this.catalog=catalog;this.receiving=receiving;}

  @GetMapping("/") public String home(Model model){
    var data=dashboard.execute(); Map<Long,ProductView> products=productsById(data.products()); List<CallView> calls=callViews(products);
    model.addAttribute("pagina","painel");
    model.addAttribute("abertos",calls.stream().filter(CallView::aberto).toList());
    model.addAttribute("emPosse",holdings(calls));
    model.addAttribute("repor",products.values().stream().filter(p->p.ativo()&&p.estoqueAtual().compareTo(p.estoqueMinimo())<=0).sorted(Comparator.comparing(ProductView::nome)).toList());
    model.addAttribute("movimentos",data.movements().stream().limit(8).map(m->movementView(m,products.get(m.productId()))).toList());
    model.addAttribute("totalProdutos",data.activeProducts());model.addAttribute("alertas",data.lowStockProducts());model.addAttribute("entradas",data.entries());model.addAttribute("saidas",data.issues());
    return "painel";
  }
  @GetMapping("/atendimentos") public String calls(Model model){
    Map<Long,ProductView> products=productsById(dashboard.execute().products());
    model.addAttribute("pagina","atendimentos");model.addAttribute("atendimentos",callViews(products));
    model.addAttribute("funcionarios",registry.employees().stream().filter(Employee::active).toList());model.addAttribute("clientes",registry.clients());
    model.addAttribute("produtos",products.values().stream().filter(ProductView::ativo).sorted(Comparator.comparing(ProductView::nome)).toList());model.addAttribute("tiposItem",ItemKind.values());
    return "atendimentos";
  }
  @GetMapping("/atendimentos/{id}") public String call(@PathVariable Long id,Model model){
    Map<Long,ProductView> products=productsById(dashboard.execute().products());
    CallView call=callViews(products).stream().filter(c->c.id().equals(id)).findFirst().orElseThrow(()->new ResponseStatusException(NOT_FOUND));
    model.addAttribute("pagina","atendimentos");model.addAttribute("a",call);model.addAttribute("tiposItem",ItemKind.values());
    model.addAttribute("fotos",photos.of(new Photo.Owner(Photo.OwnerType.DEVOLUCAO,id)));
    model.addAttribute("funcionarios",registry.employees().stream().filter(Employee::active).sorted(Comparator.comparing(Employee::name)).toList());
    model.addAttribute("produtos",products.values().stream().filter(ProductView::ativo).sorted(Comparator.comparing(ProductView::nome)).toList());
    return "atendimento";
  }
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
    model.addAttribute("movimentos",data.movements().stream().filter(m->m.productId().equals(id)).limit(30).map(m->movementView(m,p)).toList());
    model.addAttribute("fotos",photos.of(new Photo.Owner(Photo.OwnerType.ITEM,id)));
    return "item";
  }
  @GetMapping("/movimentos") public String movementsPage(Model model){
    var data=dashboard.execute(); Map<Long,ProductView> products=productsById(data.products());
    model.addAttribute("pagina","movimentos");model.addAttribute("movimentos",data.movements().stream().map(m->movementView(m,products.get(m.productId()))).toList());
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

  @PostMapping("/produtos") public String createProduct(@ModelAttribute ProductForm form,RedirectAttributes flash){
    return run(flash,"/estoque","Item cadastrado.",()->createProduct.execute(new CreateProductUseCase.Command(form.codigo(),form.nome(),form.categoria(),form.unidade(),form.estoqueMinimo(),form.tipoItem(),false,form.fabricante())));
  }
  @PostMapping("/movimentos") public String registerMovement(@ModelAttribute MovementForm form,RedirectAttributes flash){
    return run(flash,"/movimentos","Movimento registrado e saldo atualizado.",()->registerMovement.execute(new RegisterStockMovementUseCase.Command(form.productId(),form.type(),form.reason(),form.quantity(),form.responsible(),null,form.originDestination(),form.document(),form.note(),form.type()==MovementType.ENTRADA?form.condicao():null)));
  }
  @PostMapping("/funcionarios") public String createEmployee(@RequestParam String nome,@RequestParam(required=false) String telefone,RedirectAttributes flash){return run(flash,"/funcionarios","Funcionário cadastrado.",()->registry.createEmployee(nome,telefone));}
  @PostMapping("/clientes") public String createClient(@RequestParam String nome,@RequestParam(required=false) String documento,@RequestParam(required=false) String endereco,@RequestParam(required=false) String telefone,RedirectAttributes flash){return run(flash,"/clientes","Cliente cadastrado.",()->registry.createClient(nome,documento,endereco,telefone));}
  /** Linhas do formulário chegam como listas paralelas (itemId[i], quantidade[i]); linhas sem item são ignoradas. */
  @PostMapping("/atendimentos") public String openCall(@RequestParam(name="funcionarioId",required=false) List<Long> funcionarioIds,@RequestParam(required=false) Long clienteId,@RequestParam(required=false) String descricao,
                                                       @RequestParam(required=false) String responsavel,@RequestParam(name="itemId",required=false) List<Long> itemIds,@RequestParam(name="quantidade",required=false) List<BigDecimal> quantities,RedirectAttributes flash){
    List<DispatchTechnicianUseCase.Item> items=new ArrayList<>();
    for(int i=0;itemIds!=null&&i<itemIds.size();i++) if(itemIds.get(i)!=null) items.add(new DispatchTechnicianUseCase.Item(itemIds.get(i),quantities!=null&&i<quantities.size()?quantities.get(i):null));
    try{var call=dispatch.dispatch(new DispatchTechnicianUseCase.Command(funcionarioIds==null?List.of():funcionarioIds.stream().filter(Objects::nonNull).toList(),clienteId,descricao,responsavel,items));
      flash.addFlashAttribute("sucesso",items.isEmpty()?"Atendimento aberto.":"Saída registrada: "+items.size()+(items.size()==1?" item":" itens")+" com o técnico.");return "redirect:/atendimentos/"+call.id();}
    catch(IllegalArgumentException|InsufficientStockException|ProductNotFoundException e){flash.addFlashAttribute("erro",e.getMessage());return "redirect:/atendimentos";}
  }
  @PostMapping("/atendimentos/{id}/retirar") public String withdraw(@PathVariable Long id,@ModelAttribute ItemForm f,RedirectAttributes flash){return run(flash,"/atendimentos/"+id,"Retirada registrada.",()->fieldService.withdraw(id,f.productId(),f.quantidade(),f.responsavel()));}
  /** Foto opcional do estado do item na volta; se só a foto falhar, a devolução continua registrada. */
  @PostMapping("/atendimentos/{id}/devolver") public String giveBack(@PathVariable Long id,@ModelAttribute ItemForm f,@RequestParam(required=false) MultipartFile foto,RedirectAttributes flash){
    String target=run(flash,"/atendimentos/"+id,"Devolução registrada.",()->fieldService.giveBack(id,f.productId(),f.quantidade(),f.responsavel(),Boolean.TRUE.equals(f.defeito())?ItemCondition.DEFEITO:null));
    byte[] content=bytes(foto);
    if(content!=null&&!flash.getFlashAttributes().containsKey("erro")){
      String item=dashboard.execute().products().stream().filter(p->p.id().equals(f.productId())).map(Product::name).findFirst().orElse("item");
      try{photos.upload(new Photo.Owner(Photo.OwnerType.DEVOLUCAO,id),content,"Devolução: "+item,f.responsavel());flash.addFlashAttribute("sucesso","Devolução registrada com foto.");}
      catch(IllegalArgumentException e){flash.addFlashAttribute("erro","Devolução registrada, mas a foto não foi salva: "+e.getMessage());}
    }
    return target;
  }
  @PostMapping("/atendimentos/{id}/usar") public String use(@PathVariable Long id,@ModelAttribute ItemForm f,RedirectAttributes flash){return run(flash,"/atendimentos/"+id,"Uso no cliente registrado.",()->fieldService.use(id,f.productId(),f.quantidade()));}
  @PostMapping("/atendimentos/{id}/encerrar") public String close(@PathVariable Long id,RedirectAttributes flash){return run(flash,"/atendimentos/"+id,"Atendimento encerrado.",()->fieldService.close(id));}

  @GetMapping("/api/produtos") @ResponseBody public List<ProductView> products(){return dashboard.execute().products().stream().map(EstoqueController::view).toList();}
  @GetMapping("/api/movimentos") @ResponseBody public List<MovementView> movements(){var data=dashboard.execute();Map<Long,ProductView> byId=productsById(data.products());return data.movements().stream().limit(20).map(m->movementView(m,byId.get(m.productId()))).toList();}
  @GetMapping("/api/atendimentos") @ResponseBody public List<CallView> callsApi(){return callViews(productsById(dashboard.execute().products()));}

  private static Map<Long,ProductView> productsById(List<Product> products){return products.stream().map(EstoqueController::view).collect(Collectors.toMap(ProductView::id,Function.identity()));}
  private List<CallView> callViews(Map<Long,ProductView> products){
    Map<Long,Employee> employees=registry.employees().stream().collect(Collectors.toMap(Employee::id,Function.identity()));
    Map<Long,Client> clients=registry.clients().stream().collect(Collectors.toMap(Client::id,Function.identity()));
    return fieldService.all().stream().map(c->new CallView(c.id(),employees.get(c.employeeId()),c.employeeIds().stream().map(employees::get).filter(Objects::nonNull).toList(),clients.get(c.clientId()),c.description(),c.openedAt(),c.closedAt(),c.isOpen(),
      c.items().stream().map(i->new CallItemView(products.get(i.productId()),i.withdrawn(),i.returned(),i.used(),i.pending())).toList())).toList();
  }
  private static List<HoldingView> holdings(List<CallView> calls){return calls.stream().flatMap(c->c.itens().stream().filter(i->i.pendente().signum()>0).map(i->new HoldingView(c,i))).toList();}
  private static EmployeeView employeeView(Employee e,List<CallView> calls){
    List<CallView> open=calls.stream().filter(c->c.aberto()&&c.temTecnico(e.id())).toList(); // calls already newest first
    return new EmployeeView(e.id(),e.name(),e.phone(),e.active(),open.isEmpty()?null:open.get(0),holdings(calls.stream().filter(c->c.temTecnico(e.id())).toList()));
  }
  private static ProductView view(Product p){return new ProductView(p.id(),p.sku(),p.name(),p.category(),p.unit(),p.stockOnHand(),p.minimumStock(),p.active(),p.kind(),p.averageCost(),p.manufacturer()==null?null:p.manufacturer().name());}
  private static MovementView movementView(StockMovement m,ProductView p){return new MovementView(m.id(),m.type(),m.reason(),m.quantity(),m.responsible(),m.employee(),m.originDestination(),m.document(),m.note(),m.occurredAt(),m.condition(),p);}
  public record ProductForm(String codigo,String nome,String categoria,String unidade,BigDecimal estoqueMinimo,ItemKind tipoItem,String fabricante){}
  public record MovementForm(Long productId,MovementType type,MovementReason reason,BigDecimal quantity,String responsible,String originDestination,String document,String note,ItemCondition condicao){}
  public record ItemForm(Long productId,BigDecimal quantidade,String responsavel,Boolean defeito){}
  public record ProductView(Long id,String codigo,String nome,String categoria,String unidade,BigDecimal estoqueAtual,BigDecimal estoqueMinimo,boolean ativo,ItemKind tipoItem,BigDecimal custoMedio,String fabricante){
    /** Nome usado nas listas de seleção: "ID FACE — CONTROL ID". */
    public String nomeCompleto(){return fabricante==null?nome:nome+" — "+fabricante;}
    public boolean repor(){return estoqueAtual.compareTo(estoqueMinimo)<=0;}
  }
  public record MovementView(Long id,MovementType tipo,MovementReason motivo,BigDecimal quantidade,String responsavel,String funcionario,String origemDestino,String documento,String observacao,LocalDateTime realizadoEm,ItemCondition condicao,ProductView produto){}
  public record EmployeeView(Long id,String nome,String telefone,boolean ativo,CallView atendimentoAtual,List<HoldingView> emPosse){}
  public record CallItemView(ProductView produto,BigDecimal retirado,BigDecimal devolvido,BigDecimal usado,BigDecimal pendente){}
  public record CallView(Long id,Employee funcionario,List<Employee> equipe,Client cliente,String descricao,LocalDateTime abertoEm,LocalDateTime encerradoEm,boolean aberto,List<CallItemView> itens){
    public BigDecimal pendente(){return itens.stream().map(CallItemView::pendente).reduce(BigDecimal.ZERO,BigDecimal::add);}
    /** "Arthur, Bruno e Carla" */
    public String nomes(){List<String> n=equipe.stream().map(Employee::name).toList();return n.size()<2?String.join("",n):String.join(", ",n.subList(0,n.size()-1))+" e "+n.get(n.size()-1);}
    public boolean temTecnico(Long id){return equipe.stream().anyMatch(e->e.id().equals(id));}
  }
  public record HoldingView(CallView atendimento,CallItemView item){}
}

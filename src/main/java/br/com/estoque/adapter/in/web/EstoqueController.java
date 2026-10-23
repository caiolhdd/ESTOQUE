package br.com.estoque.adapter.in.web;

import br.com.estoque.application.port.in.*;
import br.com.estoque.domain.catalog.*;
import br.com.estoque.domain.fieldservice.ServiceCall;
import br.com.estoque.domain.inventory.*;
import br.com.estoque.domain.people.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** HTTP adapter: translates web forms into application commands and domain results into view models. */
@Controller
public class EstoqueController {
  private final CreateProductUseCase createProduct; private final RegisterStockMovementUseCase registerMovement; private final GetDashboardUseCase dashboard; private final ManageRegistryUseCase registry; private final FieldServiceUseCase fieldService;
  public EstoqueController(CreateProductUseCase createProduct,RegisterStockMovementUseCase registerMovement,GetDashboardUseCase dashboard,ManageRegistryUseCase registry,FieldServiceUseCase fieldService){this.createProduct=createProduct;this.registerMovement=registerMovement;this.dashboard=dashboard;this.registry=registry;this.fieldService=fieldService;}

  @GetMapping("/") public String index(Model model){
    var data=dashboard.execute(); Map<Long,ProductView> products=new HashMap<>();
    List<ProductView> productViews=data.products().stream().map(EstoqueController::view).toList(); productViews.forEach(p->products.put(p.id(),p));
    List<MovementView> history=data.movements().stream().map(m->movementView(m,products.get(m.productId()))).toList();
    List<CallView> calls=callViews(products);
    List<Employee> employees=registry.employees();
    model.addAttribute("produtos",productViews);model.addAttribute("movimentos",history.stream().limit(20).toList());model.addAttribute("todosMovimentos",history);
    model.addAttribute("tipos",MovementType.values());model.addAttribute("tiposItem",ItemKind.values());
    model.addAttribute("motivos",Arrays.stream(MovementReason.values()).filter(r->r!=MovementReason.LEGADO&&r!=MovementReason.TRANSFERENCIA&&!StockMovement.involvesEmployee(r)).toList());
    model.addAttribute("funcionarios",employees.stream().map(e->employeeView(e,calls)).toList());model.addAttribute("clientes",registry.clients());
    model.addAttribute("atendimentos",calls);model.addAttribute("emPosse",calls.stream().flatMap(c->c.itens().stream().filter(i->i.pendente().signum()>0).map(i->new HoldingView(c,i))).toList());
    model.addAttribute("totalProdutos",data.activeProducts());model.addAttribute("alertas",data.lowStockProducts());model.addAttribute("unidades",data.unitsOnHand());model.addAttribute("entradas",data.entries());model.addAttribute("saidas",data.issues());return "index";
  }
  @PostMapping("/produtos") public String createProduct(@ModelAttribute ProductForm form,RedirectAttributes flash){
    return run(flash,"#produtos","Produto cadastrado.",()->createProduct.execute(new CreateProductUseCase.Command(form.codigo(),form.nome(),form.categoria(),form.unidade(),form.estoqueMinimo(),form.tipoItem())));
  }
  @PostMapping("/movimentos") public String registerMovement(@ModelAttribute MovementForm form,RedirectAttributes flash){
    return run(flash,"#movimentos","Movimento registrado e saldo atualizado.",()->registerMovement.execute(new RegisterStockMovementUseCase.Command(form.productId(),form.type(),form.reason(),form.quantity(),form.responsible(),null,form.originDestination(),form.document(),form.note())));
  }
  @PostMapping("/funcionarios") public String createEmployee(@RequestParam String nome,@RequestParam(required=false) String telefone,RedirectAttributes flash){return run(flash,"#funcionarios","Funcionário cadastrado.",()->registry.createEmployee(nome,telefone));}
  @PostMapping("/clientes") public String createClient(@RequestParam String nome,@RequestParam(required=false) String documento,@RequestParam(required=false) String endereco,@RequestParam(required=false) String telefone,RedirectAttributes flash){return run(flash,"#clientes","Cliente cadastrado.",()->registry.createClient(nome,documento,endereco,telefone));}
  @PostMapping("/atendimentos") public String openCall(@RequestParam(required=false) Long funcionarioId,@RequestParam(required=false) Long clienteId,@RequestParam(required=false) String descricao,RedirectAttributes flash){return run(flash,"#atendimentos","Atendimento aberto.",()->fieldService.open(funcionarioId,clienteId,descricao));}
  @PostMapping("/atendimentos/{id}/retirar") public String withdraw(@PathVariable Long id,@ModelAttribute ItemForm f,RedirectAttributes flash){return run(flash,"#atendimento-"+id,"Retirada registrada.",()->fieldService.withdraw(id,f.productId(),f.quantidade(),f.responsavel()));}
  @PostMapping("/atendimentos/{id}/devolver") public String giveBack(@PathVariable Long id,@ModelAttribute ItemForm f,RedirectAttributes flash){return run(flash,"#atendimento-"+id,"Devolução registrada.",()->fieldService.giveBack(id,f.productId(),f.quantidade(),f.responsavel()));}
  @PostMapping("/atendimentos/{id}/usar") public String use(@PathVariable Long id,@ModelAttribute ItemForm f,RedirectAttributes flash){return run(flash,"#atendimento-"+id,"Uso no cliente registrado.",()->fieldService.use(id,f.productId(),f.quantidade()));}
  @PostMapping("/atendimentos/{id}/encerrar") public String close(@PathVariable Long id,RedirectAttributes flash){return run(flash,"#atendimentos","Atendimento encerrado.",()->fieldService.close(id));}

  @GetMapping("/api/produtos") @ResponseBody public List<ProductView> products(){return dashboard.execute().products().stream().map(EstoqueController::view).toList();}
  @GetMapping("/api/movimentos") @ResponseBody public List<MovementView> movements(){var data=dashboard.execute();Map<Long,ProductView> byId=productsById();return data.movements().stream().limit(20).map(m->movementView(m,byId.get(m.productId()))).toList();}
  @GetMapping("/api/atendimentos") @ResponseBody public List<CallView> calls(){return callViews(productsById());}

  private String run(RedirectAttributes flash,String anchor,String success,Supplier<?> action){
    try{action.get();flash.addFlashAttribute("sucesso",success);}
    catch(IllegalArgumentException|InsufficientStockException|ProductNotFoundException e){flash.addFlashAttribute("erro",e.getMessage());}
    return "redirect:/"+anchor;
  }
  private Map<Long,ProductView> productsById(){return dashboard.execute().products().stream().map(EstoqueController::view).collect(Collectors.toMap(ProductView::id,Function.identity()));}
  private List<CallView> callViews(Map<Long,ProductView> products){
    Map<Long,Employee> employees=registry.employees().stream().collect(Collectors.toMap(Employee::id,Function.identity()));
    Map<Long,Client> clients=registry.clients().stream().collect(Collectors.toMap(Client::id,Function.identity()));
    return fieldService.all().stream().map(c->new CallView(c.id(),employees.get(c.employeeId()),clients.get(c.clientId()),c.description(),c.openedAt(),c.closedAt(),c.isOpen(),
      c.items().stream().map(i->new CallItemView(products.get(i.productId()),i.withdrawn(),i.returned(),i.used(),i.pending())).toList())).toList();
  }
  private static EmployeeView employeeView(Employee e,List<CallView> calls){
    List<CallView> open=calls.stream().filter(c->c.aberto()&&c.funcionario().id().equals(e.id())).toList(); // calls already newest first
    long items=open.stream().flatMap(c->c.itens().stream()).filter(i->i.pendente().signum()>0).count();
    return new EmployeeView(e.id(),e.name(),e.phone(),e.active(),open.isEmpty()?null:open.get(0).cliente(),items);
  }
  private static ProductView view(Product p){return new ProductView(p.id(),p.sku(),p.name(),p.category(),p.unit(),p.stockOnHand(),p.minimumStock(),p.active(),p.kind());}
  private static MovementView movementView(StockMovement m,ProductView p){return new MovementView(m.id(),m.type(),m.reason(),m.quantity(),m.responsible(),m.employee(),m.originDestination(),m.document(),m.note(),m.occurredAt(),p);}
  public record ProductForm(String codigo,String nome,String categoria,String unidade,BigDecimal estoqueMinimo,ItemKind tipoItem){}
  public record MovementForm(Long productId,MovementType type,MovementReason reason,BigDecimal quantity,String responsible,String originDestination,String document,String note){}
  public record ItemForm(Long productId,BigDecimal quantidade,String responsavel){}
  public record ProductView(Long id,String codigo,String nome,String categoria,String unidade,BigDecimal estoqueAtual,BigDecimal estoqueMinimo,boolean ativo,ItemKind tipoItem){}
  public record MovementView(Long id,MovementType tipo,MovementReason motivo,BigDecimal quantidade,String responsavel,String funcionario,String origemDestino,String documento,String observacao,LocalDateTime realizadoEm,ProductView produto){}
  public record EmployeeView(Long id,String nome,String telefone,boolean ativo,Client atendendoAgora,long itensEmPosse){}
  public record CallItemView(ProductView produto,BigDecimal retirado,BigDecimal devolvido,BigDecimal usado,BigDecimal pendente){}
  public record CallView(Long id,Employee funcionario,Client cliente,String descricao,LocalDateTime abertoEm,LocalDateTime encerradoEm,boolean aberto,List<CallItemView> itens){}
  public record HoldingView(CallView atendimento,CallItemView item){}
}

package br.com.estoque.adapter.in.web;

import br.com.estoque.application.port.in.*;
import br.com.estoque.domain.catalog.*;
import br.com.estoque.domain.inventory.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/** HTTP adapter: translates web forms into application commands and domain results into view models. */
@Controller
public class EstoqueController {
  private final CreateProductUseCase createProduct; private final RegisterStockMovementUseCase registerMovement; private final GetDashboardUseCase dashboard;
  public EstoqueController(CreateProductUseCase createProduct,RegisterStockMovementUseCase registerMovement,GetDashboardUseCase dashboard){this.createProduct=createProduct;this.registerMovement=registerMovement;this.dashboard=dashboard;}

  @GetMapping("/") public String index(Model model){
    var data=dashboard.execute(); Map<Long,ProductView> products=new HashMap<>();
    List<ProductView> productViews=data.products().stream().map(EstoqueController::view).toList(); productViews.forEach(p->products.put(p.id(),p));
    List<MovementView> history=data.movements().stream().map(m->movementView(m,products.get(m.productId()))).toList();
    model.addAttribute("produtos",productViews);model.addAttribute("movimentos",history.stream().limit(20).toList());model.addAttribute("todosMovimentos",history);
    model.addAttribute("tipos",MovementType.values());model.addAttribute("motivos",Arrays.stream(MovementReason.values()).filter(r->r!=MovementReason.LEGADO&&r!=MovementReason.TRANSFERENCIA).toList());
    model.addAttribute("totalProdutos",data.activeProducts());model.addAttribute("alertas",data.lowStockProducts());model.addAttribute("unidades",data.unitsOnHand());model.addAttribute("entradas",data.entries());model.addAttribute("saidas",data.issues());return "index";
  }
  @PostMapping("/produtos") public String createProduct(@ModelAttribute ProductForm form,RedirectAttributes flash){
    try{createProduct.execute(new CreateProductUseCase.Command(form.codigo(),form.nome(),form.categoria(),form.unidade(),form.estoqueMinimo()));flash.addFlashAttribute("sucesso","Produto cadastrado.");}
    catch(IllegalArgumentException e){flash.addFlashAttribute("erro",e.getMessage());}
    return "redirect:/#produtos";
  }
  @PostMapping("/movimentos") public String registerMovement(@ModelAttribute MovementForm form,RedirectAttributes flash){
    try{registerMovement.execute(new RegisterStockMovementUseCase.Command(form.productId(),form.type(),form.reason(),form.quantity(),form.responsible(),form.originDestination(),form.document(),form.note()));flash.addFlashAttribute("sucesso","Movimento registrado e saldo atualizado.");}
    catch(IllegalArgumentException e){flash.addFlashAttribute("erro",e.getMessage());}
    catch(InsufficientStockException e){flash.addFlashAttribute("erro",e.getMessage());}
    return "redirect:/#movimentos";
  }
  @GetMapping("/api/produtos") @ResponseBody public List<ProductView> products(){return dashboard.execute().products().stream().map(EstoqueController::view).toList();}
  @GetMapping("/api/movimentos") @ResponseBody public List<MovementView> movements(){var data=dashboard.execute();Map<Long,ProductView> byId=new HashMap<>();data.products().stream().map(EstoqueController::view).forEach(p->byId.put(p.id(),p));return data.movements().stream().limit(20).map(m->movementView(m,byId.get(m.productId()))).toList();}
  private static ProductView view(Product p){return new ProductView(p.id(),p.sku(),p.name(),p.category(),p.unit(),p.stockOnHand(),p.minimumStock(),p.active());}
  private static MovementView movementView(StockMovement m,ProductView p){return new MovementView(m.id(),m.type(),m.reason(),m.quantity(),m.responsible(),m.originDestination(),m.document(),m.note(),m.occurredAt(),p);}
  public record ProductForm(String codigo,String nome,String categoria,String unidade,BigDecimal estoqueMinimo){}
  public record MovementForm(Long productId,MovementType type,MovementReason reason,BigDecimal quantity,String responsible,String originDestination,String document,String note){}
  public record ProductView(Long id,String codigo,String nome,String categoria,String unidade,BigDecimal estoqueAtual,BigDecimal estoqueMinimo,boolean ativo){}
  public record MovementView(Long id,MovementType tipo,MovementReason motivo,BigDecimal quantidade,String responsavel,String origemDestino,String documento,String observacao,LocalDateTime realizadoEm,ProductView produto){}
}

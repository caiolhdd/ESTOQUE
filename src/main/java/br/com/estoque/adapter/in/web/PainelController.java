package br.com.estoque.adapter.in.web;

import br.com.estoque.application.port.in.GetDashboardUseCase;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.*;

import static br.com.estoque.adapter.in.web.TelaViews.*;

/** Painel inicial: atendimentos abertos, itens em posse, reposição e últimas movimentações. */
@Controller
public class PainelController {
  private final GetDashboardUseCase dashboard; private final TelaViews telas;
  public PainelController(GetDashboardUseCase dashboard,TelaViews telas){this.dashboard=dashboard;this.telas=telas;}

  @GetMapping("/") public String home(Model model){
    var data=dashboard.execute(); Map<Long,ProductView> products=productsById(data.products()); List<CallView> calls=telas.callViews(products);
    model.addAttribute("pagina","painel");
    model.addAttribute("abertos",calls.stream().filter(CallView::aberto).toList());
    model.addAttribute("emPosse",holdings(calls));
    model.addAttribute("repor",products.values().stream().filter(p->p.ativo()&&p.estoqueAtual().compareTo(p.estoqueMinimo())<=0).sorted(Comparator.comparing(ProductView::nome)).toList());
    Map<Long,String> modelos=telas.nomesModelos();Map<Long,String> motivosNomes=telas.nomesMotivos();
    model.addAttribute("movimentos",data.movements().stream().limit(8).map(m->movementView(m,products.get(m.productId()),modelos,motivosNomes)).toList());
    model.addAttribute("totalProdutos",data.activeProducts());model.addAttribute("alertas",data.lowStockProducts());model.addAttribute("entradas",data.entries());model.addAttribute("saidas",data.issues());
    return "painel";
  }
}

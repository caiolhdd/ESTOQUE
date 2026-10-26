package br.com.estoque.adapter.in.web;

import br.com.estoque.application.port.in.*;
import br.com.estoque.domain.fieldservice.PosseTecnico;
import br.com.estoque.domain.inventory.StockMovement;
import br.com.estoque.domain.people.Employee;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

import static br.com.estoque.adapter.in.web.TelaViews.*;
import static br.com.estoque.adapter.in.web.WebActions.run;

/** Entregas de material a técnicos (rotas /posses): saída de vários itens que ficam com o técnico até voltar ou serem usados. */
@Controller
public class EntregaController {
  private final PosseTecnicoUseCase posses; private final GetDashboardUseCase dashboard; private final ManageRegistryUseCase registry; private final TelaViews telas;
  public EntregaController(PosseTecnicoUseCase posses,GetDashboardUseCase dashboard,ManageRegistryUseCase registry,TelaViews telas){this.posses=posses;this.dashboard=dashboard;this.registry=registry;this.telas=telas;}

  /** O histórico vem das movimentações de técnico com documento "Posse #id". */
  @GetMapping("/posses") public String possessions(Model model){
    var data=dashboard.execute();Map<Long,ProductView> produtos=productsById(data.products());Map<Long,String> modelos=telas.nomesModelos();Map<Long,String> motivosNomes=telas.nomesMotivos();
    model.addAttribute("pagina","posses");
    model.addAttribute("posses",posses.listar().stream().sorted(Comparator.comparing(PosseTecnico::id).reversed()).toList());
    model.addAttribute("itensPorId",produtos);
    model.addAttribute("tecnicos",registry.employees().stream().collect(Collectors.toMap(Employee::id,Employee::name)));
    model.addAttribute("historico",data.movements().stream().filter(m->StockMovement.involvesEmployee(m.reason())&&m.document()!=null&&m.document().startsWith("Posse #"))
      .sorted(Comparator.comparing(StockMovement::occurredAt)).map(m->movementView(m,produtos.get(m.productId()),modelos,motivosNomes)).collect(Collectors.groupingBy(MovementView::documento)));
    model.addAttribute("produtos",ativosPorNome(produtos));
    model.addAttribute("funcionarios",telas.funcionariosAtivos());
    model.addAttribute("tecnicosAtivos",telas.funcionariosAtivos().stream().filter(Employee::tecnico).toList());
    model.addAttribute("atendimentos",telas.callViews(produtos).stream().filter(CallView::aberto).toList());
    return "posses";
  }
  @PostMapping("/posses") public String createPossession(@ModelAttribute PosseForm form,RedirectAttributes flash){
    List<PosseTecnicoUseCase.Item> itens=new ArrayList<>();
    if(form.productIds()!=null)for(int i=0;i<form.productIds().size();i++)itens.add(new PosseTecnicoUseCase.Item(form.productIds().get(i),form.quantidades()!=null&&i<form.quantidades().size()?form.quantidades().get(i):null));
    return run(flash,"/posses","Posse criada e saída registrada.",()->posses.criar(form.tecnicoId(),form.dataSaida(),form.horaSaida(),form.observacao(),itens,form.responsavel()));
  }
  @PostMapping("/posses/{id}/devolver") public String returnPossession(@PathVariable Long id,@RequestParam Long productId,@RequestParam BigDecimal quantidade,@RequestParam String responsavel,RedirectAttributes flash){return run(flash,"/posses","Devolução da posse registrada.",()->posses.devolver(id,productId,quantidade,responsavel));}
  @PostMapping("/posses/{id}/relacionar") public String linkPossession(@PathVariable Long id,@RequestParam Long productId,@RequestParam Long atendimentoId,@RequestParam BigDecimal quantidade,RedirectAttributes flash){return run(flash,"/posses","Item relacionado ao atendimento.",()->posses.relacionar(id,productId,atendimentoId,quantidade));}

  public record PosseForm(Long tecnicoId,java.time.LocalDate dataSaida,java.time.LocalTime horaSaida,String observacao,String responsavel,List<Long> productIds,List<BigDecimal> quantidades){}
}

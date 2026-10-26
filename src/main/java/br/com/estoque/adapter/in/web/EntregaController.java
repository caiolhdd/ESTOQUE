package br.com.estoque.adapter.in.web;

import br.com.estoque.application.port.in.*;
import br.com.estoque.domain.fieldservice.PosseTecnico;
import br.com.estoque.domain.inventory.StockMovement;
import br.com.estoque.domain.people.Employee;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

import static br.com.estoque.adapter.in.web.TelaViews.*;
import static br.com.estoque.adapter.in.web.WebActions.run;
import static org.springframework.http.HttpStatus.NOT_FOUND;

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
  /** Folha para imprimir e assinar: quem entregou, quem recebeu e os itens. */
  @GetMapping("/posses/{id}/comprovante") public String receipt(@PathVariable Long id,Model model){
    var p=posses.listar().stream().filter(x->x.id().equals(id)).findFirst().orElseThrow(()->new ResponseStatusException(NOT_FOUND));
    var data=dashboard.execute();
    model.addAttribute("p",p);model.addAttribute("itensPorId",productsById(data.products()));
    model.addAttribute("tecnico",registry.employees().stream().filter(e->e.id().equals(p.tecnicoId())).map(Employee::name).findFirst().orElse("—"));
    // Quem entregou fica na primeira saída da entrega.
    model.addAttribute("entregouPor",data.movements().stream().filter(m->("Posse #"+id).equals(m.document())&&m.type()==br.com.estoque.domain.inventory.MovementType.SAIDA).min(Comparator.comparing(StockMovement::occurredAt)).map(StockMovement::responsible).orElse(null));
    return "comprovante-entrega";
  }
  /** Tudo o que está com o funcionário (entregas e atendimentos) e o histórico em nome dele. */
  @GetMapping("/funcionarios/{id}") public String technician(@PathVariable Long id,Model model){
    Employee f=registry.employees().stream().filter(e->e.id().equals(id)).findFirst().orElseThrow(()->new ResponseStatusException(NOT_FOUND));
    var data=dashboard.execute();Map<Long,ProductView> produtos=productsById(data.products());
    List<ComEle> comEle=new ArrayList<>();
    for(PosseTecnico p:posses.listar())if(p.tecnicoId().equals(id))for(var i:p.itens())if(i.emPosse().signum()>0)
      comEle.add(new ComEle(produtos.get(i.productId()),i.emPosse(),"Entrega #"+p.id(),"/posses",p.dataSaida()));
    for(var h:holdings(telas.callViews(produtos).stream().filter(c->c.aberto()&&c.temTecnico(id)).toList()))
      comEle.add(new ComEle(h.item().produto(),h.item().pendente(),"Atendimento #"+h.atendimento().id()+" · "+(h.atendimento().cliente()==null?"":h.atendimento().cliente().name()),"/atendimentos/"+h.atendimento().id(),h.atendimento().dataAtendimento()));
    Map<Long,String> modelos=telas.nomesModelos();Map<Long,String> motivosNomes=telas.nomesMotivos();
    model.addAttribute("pagina","funcionarios");model.addAttribute("f",f);model.addAttribute("comEle",comEle);
    model.addAttribute("historico",data.movements().stream().filter(m->m.employee()!=null&&m.employee().equalsIgnoreCase(f.name())).limit(100).map(m->movementView(m,produtos.get(m.productId()),modelos,motivosNomes)).toList());
    return "tecnico";
  }
  public record ComEle(ProductView produto,BigDecimal quantidade,String origem,String link,java.time.LocalDate desde){}

  @PostMapping("/posses") public String createPossession(@ModelAttribute PosseForm form,RedirectAttributes flash){
    List<PosseTecnicoUseCase.Item> itens=new ArrayList<>();
    if(form.productIds()!=null)for(int i=0;i<form.productIds().size();i++)itens.add(new PosseTecnicoUseCase.Item(form.productIds().get(i),form.quantidades()!=null&&i<form.quantidades().size()?form.quantidades().get(i):null));
    return run(flash,"/posses","Posse criada e saída registrada.",()->posses.criar(form.tecnicoId(),form.dataSaida(),form.horaSaida(),form.observacao(),itens,form.responsavel()));
  }
  @PostMapping("/posses/{id}/devolver") public String returnPossession(@PathVariable Long id,@RequestParam Long productId,@RequestParam BigDecimal quantidade,@RequestParam String responsavel,RedirectAttributes flash){return run(flash,"/posses","Devolução da posse registrada.",()->posses.devolver(id,productId,quantidade,responsavel));}
  @PostMapping("/posses/{id}/relacionar") public String linkPossession(@PathVariable Long id,@RequestParam Long productId,@RequestParam Long atendimentoId,@RequestParam BigDecimal quantidade,RedirectAttributes flash){return run(flash,"/posses","Item relacionado ao atendimento.",()->posses.relacionar(id,productId,atendimentoId,quantidade));}

  public record PosseForm(Long tecnicoId,java.time.LocalDate dataSaida,java.time.LocalTime horaSaida,String observacao,String responsavel,List<Long> productIds,List<BigDecimal> quantidades){}
}

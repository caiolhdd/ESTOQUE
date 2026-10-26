package br.com.estoque.adapter.in.web;

import br.com.estoque.application.port.in.*;
import br.com.estoque.application.port.out.StockMovementRepositoryPort;
import br.com.estoque.domain.catalog.Product;
import br.com.estoque.domain.inventory.*;
import br.com.estoque.domain.people.Client;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

import static br.com.estoque.adapter.in.web.TelaViews.*;
import static br.com.estoque.adapter.in.web.WebActions.run;

/** Movimentações: histórico paginado, movimento avulso e entrada/saída em lote. */
@Controller
public class MovimentoController {
  private final GetDashboardUseCase dashboard; private final StockMovementRepositoryPort movimentosRepo; private final RegisterStockMovementUseCase registerMovement;
  private final MovimentarLoteUseCase lote; private final ManageRegistryUseCase registry; private final ReceivingUseCase receiving; private final CatalogQuery catalog;
  private final GerenciarModeloProdutoUseCase gerenciarModelo; private final TelaViews telas;

  public MovimentoController(GetDashboardUseCase dashboard,StockMovementRepositoryPort movimentosRepo,RegisterStockMovementUseCase registerMovement,MovimentarLoteUseCase lote,
                             ManageRegistryUseCase registry,ReceivingUseCase receiving,CatalogQuery catalog,GerenciarModeloProdutoUseCase gerenciarModelo,TelaViews telas){
    this.dashboard=dashboard;this.movimentosRepo=movimentosRepo;this.registerMovement=registerMovement;this.lote=lote;this.registry=registry;this.receiving=receiving;this.catalog=catalog;this.gerenciarModelo=gerenciarModelo;this.telas=telas;
  }

  @GetMapping("/movimentos") public String movementsPage(@RequestParam(defaultValue="0") int offset,Model model){
    var data=dashboard.execute(); Map<Long,ProductView> products=productsById(data.products());
    Map<Long,String> modelos=telas.nomesModelos();Map<Long,String> motivosNomes=telas.nomesMotivos();
    var paginaMovimentos=movimentosRepo.findRecent(20,Math.max(0,offset));
    model.addAttribute("pagina","movimentos");model.addAttribute("movimentos",paginaMovimentos.stream().map(m->movementView(m,products.get(m.productId()),modelos,motivosNomes)).toList());
    model.addAttribute("offsetAtual",Math.max(0,offset));model.addAttribute("proximoOffset",Math.max(0,offset)+paginaMovimentos.size());model.addAttribute("temMaisMovimentos",paginaMovimentos.size()==20);
    model.addAttribute("produtos",ativosPorNome(products));
    model.addAttribute("motivos",telas.motivosAtivos());
    model.addAttribute("nomesMotivo",telas.nomesMotivoFiltro());
    model.addAttribute("funcionarios",telas.nomesFuncionariosAtivos());
    model.addAttribute("clientes",nomesClientes());
    model.addAttribute("fornecedores",nomesFornecedores());
    // Origens/destinos que já aparecem no histórico: base do filtro "saídas para o cliente X".
    model.addAttribute("locais",locais(data.movements()));
    model.addAttribute("outrosLocais",outrosLocais(data.movements()));
    return "movimentos";
  }
  /** Planilha com todas as movimentações (não só as 20 da tela), da mais recente para a mais antiga. */
  @GetMapping("/movimentos/exportar.csv") public org.springframework.http.ResponseEntity<byte[]> exportMovements(){
    var data=dashboard.execute();Map<Long,ProductView> products=productsById(data.products());Map<Long,String> modelos=telas.nomesModelos();Map<Long,String> motivosNomes=telas.nomesMotivos();var fmt=new Formats();
    var hora=java.time.format.DateTimeFormatter.ofPattern("HH:mm");var dia=java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
    var linhas=data.movements().stream().map(m->movementView(m,products.get(m.productId()),modelos,motivosNomes)).map(x->Arrays.<Object>asList(
      x.realizadoEm()==null?null:x.realizadoEm().format(dia),x.realizadoEm()==null?null:x.realizadoEm().format(hora),x.tipo()==MovementType.ENTRADA?"Entrada":"Saída",canal(x),
      x.motivoNome()!=null?x.motivoNome():fmt.reason(x.motivo()),x.produto()==null?null:x.produto().codigo(),x.produto()==null?null:x.produto().nome(),x.modelo(),x.quantidade(),x.produto()==null?null:x.produto().unidade(),
      x.responsavel(),x.funcionario(),x.origemDestino(),x.documento(),x.observacao(),x.condicao()==null?null:x.condicao().name())).toList();
    return Csv.arquivo("movimentacoes-"+LocalDate.now()+".csv",List.of("Data","Hora","Operação","Tipo de saída","Motivo","Código","Item","Modelo","Quantidade","Unidade","Responsável (estoque)","Técnico/funcionário","Origem/destino","Documento","Observação","Condição"),linhas);
  }
  /** Mesma regra da etiqueta da tela: atendimento, entrega (motivo de técnico) ou avulsa. */
  private static String canal(MovementView x){return x.atendimentoId()!=null?"Atendimento":StockMovement.involvesEmployee(x.motivo())?"Entrega":x.tipo()==MovementType.SAIDA?"Avulsa":"";}
  @PostMapping("/movimentos") public String registerMovement(@ModelAttribute MovementForm form,RedirectAttributes flash){
    return run(flash,"/movimentos","Movimento registrado e saldo atualizado.",()->{var motivo=telas.motivo(form.motivoId(),form.type());var feito=registerMovement.execute(new RegisterStockMovementUseCase.Command(form.productId(),form.type(),motivo.getBase(),form.quantity(),form.responsible(),null,form.originDestination(),form.document(),form.note(),form.type()==MovementType.ENTRADA?form.condicao():null));telas.nomearMotivo(List.of(feito),motivo.getNome());return feito;});
  }
  @GetMapping("/movimentos/lote") public String lotePage(@RequestParam(defaultValue="SAIDA") MovementType tipo,Model model){
    model.addAttribute("pagina",tipo==MovementType.SAIDA?"lote":"movimentos");model.addAttribute("tipo",tipo);model.addAttribute("fabricantes",catalog.manufacturers());model.addAttribute("categorias",telas.categorias());
    model.addAttribute("produtos",dashboard.execute().products().stream().filter(Product::active).map(TelaViews::view).sorted(Comparator.comparing(ProductView::nome)).toList());
    model.addAttribute("motivos",telas.motivos(tipo));
    model.addAttribute("funcionarios",telas.nomesFuncionariosAtivos());
    model.addAttribute("modelos",gerenciarModelo.listarTodos());model.addAttribute("disponiveis",telas.seriesEmEstoque());
    model.addAttribute("clientes",nomesClientes());model.addAttribute("fornecedores",nomesFornecedores());
    model.addAttribute("locais",outrosLocais(dashboard.execute().movements()));
    return "movimento-lote";
  }
  @PostMapping("/movimentos/lote") public String registrarLote(@RequestParam MovementType tipo,@RequestParam(required=false) Long motivoId,@RequestParam LocalDate data,@RequestParam LocalTime hora,@RequestParam String responsavel,@RequestParam(required=false) String origemDestino,@RequestParam(required=false) String documento,@RequestParam(required=false) String observacao,
      @RequestParam(name="produtoId",required=false) List<Long> produtoIds,@RequestParam(name="quantidade",required=false) List<BigDecimal> quantidades,@RequestParam(name="modeloId",required=false) List<String> modeloIds,@RequestParam(name="custo",required=false) List<String> custos,@RequestParam(name="series",required=false) List<String> series,RedirectAttributes flash){
    var linhas=new ArrayList<MovimentarLoteUseCase.Linha>();
    for(int i=0;produtoIds!=null&&i<produtoIds.size();i++)linhas.add(new MovimentarLoteUseCase.Linha(produtoIds.get(i),valor(modeloIds,i)==null?null:Long.valueOf(valor(modeloIds,i)),quantidades!=null&&i<quantidades.size()?quantidades.get(i):null,
      valor(custos,i)==null?null:new BigDecimal(valor(custos,i).replace(",",".")),series!=null&&i<series.size()&&series.get(i)!=null?Arrays.asList(series.get(i).split("[\r\n,;]+")):List.of()));
    String ok=(tipo==MovementType.ENTRADA?"Recebimento":"Saída")+" registrada com "+linhas.stream().filter(l->l.produtoId()!=null).count()+" item(ns).";
    String r=run(flash,"/movimentos",ok,()->{var motivo=telas.motivo(motivoId,tipo);var feitos=lote.executar(new MovimentarLoteUseCase.Command(tipo,motivo.getBase(),LocalDateTime.of(data,hora),responsavel,origemDestino,documento,observacao,linhas));telas.nomearMotivo(feitos,motivo.getNome());return feitos;});
    return flash.getFlashAttributes().containsKey("erro")?"redirect:/movimentos/lote?tipo="+tipo:r;
  }
  private List<String> nomesClientes(){return registry.clients().stream().map(Client::name).sorted(String.CASE_INSENSITIVE_ORDER).toList();}
  private List<String> nomesFornecedores(){return receiving.suppliers().stream().map(s->s.name()).sorted(String.CASE_INSENSITIVE_ORDER).toList();}
  /** "Outros locais": destinos já digitados antes que não são cliente nem fornecedor. */
  private List<String> outrosLocais(List<StockMovement> movimentos){var c=nomesClientes();var f=nomesFornecedores();return locais(movimentos).stream().filter(l->c.stream().noneMatch(l::equalsIgnoreCase)&&f.stream().noneMatch(l::equalsIgnoreCase)).toList();}
  private static List<String> locais(List<StockMovement> movimentos){return movimentos.stream().map(StockMovement::originDestination).filter(Objects::nonNull).map(String::trim).filter(s->!s.isEmpty()).distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();}
  /** Campos vazios de linhas paralelas chegam como "": tratados como não informados. */
  private static String valor(List<String> l,int i){return l==null||i>=l.size()||l.get(i)==null||l.get(i).isBlank()?null:l.get(i).trim();}

  public record MovementForm(Long productId,MovementType type,Long motivoId,BigDecimal quantity,String responsible,String originDestination,String document,String note,ItemCondition condicao){}
}

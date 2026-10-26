package br.com.estoque.adapter.in.web;

import br.com.estoque.adapter.out.persistence.ServicoAuditoria;
import br.com.estoque.adapter.out.persistence.SpringDataFotoUnidadeSerializadaRepository;
import br.com.estoque.adapter.out.persistence.SpringDataUnidadeSerializadaRepository;
import br.com.estoque.adapter.out.persistence.UnidadeSerializadaJpaEntity;
import br.com.estoque.application.port.in.*;
import br.com.estoque.domain.catalog.*;
import br.com.estoque.domain.inventory.*;
import br.com.estoque.domain.media.Photo;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

import static br.com.estoque.adapter.in.web.TelaViews.*;
import static br.com.estoque.adapter.in.web.WebActions.run;
import static org.springframework.http.HttpStatus.NOT_FOUND;

/** Estoque: lista e página do item, cadastro (com saldo inicial), modelos e ajuste de saldo. */
@Controller
public class EstoqueController {
  private final CreateProductUseCase createProduct; private final GerenciarProdutoUseCase gerenciarProduto; private final GerenciarModeloProdutoUseCase gerenciarModelo;
  private final AjustarSaldoUseCase ajustarSaldo; private final MovimentarLoteUseCase lote; private final GetDashboardUseCase dashboard; private final PhotoUseCase photos;
  private final CatalogQuery catalog; private final ServicoAuditoria auditoria; private final SpringDataUnidadeSerializadaRepository unidades;
  private final SpringDataFotoUnidadeSerializadaRepository fotosUnidades; private final TransactionTemplate tx; private final TelaViews telas;
  private final br.com.estoque.adapter.out.persistence.SpringDataProductRepository produtosRepo;

  public EstoqueController(CreateProductUseCase createProduct,GerenciarProdutoUseCase gerenciarProduto,GerenciarModeloProdutoUseCase gerenciarModelo,AjustarSaldoUseCase ajustarSaldo,
                           MovimentarLoteUseCase lote,GetDashboardUseCase dashboard,PhotoUseCase photos,CatalogQuery catalog,ServicoAuditoria auditoria,
                           SpringDataUnidadeSerializadaRepository unidades,SpringDataFotoUnidadeSerializadaRepository fotosUnidades,TransactionTemplate tx,TelaViews telas,
                           br.com.estoque.adapter.out.persistence.SpringDataProductRepository produtosRepo){
    this.createProduct=createProduct;this.gerenciarProduto=gerenciarProduto;this.gerenciarModelo=gerenciarModelo;this.ajustarSaldo=ajustarSaldo;this.lote=lote;this.dashboard=dashboard;
    this.photos=photos;this.catalog=catalog;this.auditoria=auditoria;this.unidades=unidades;this.fotosUnidades=fotosUnidades;this.tx=tx;this.telas=telas;this.produtosRepo=produtosRepo;
  }

  @GetMapping("/estoque") public String stock(Model model){
    model.addAttribute("pagina","estoque");model.addAttribute("produtos",dashboard.execute().products().stream().map(TelaViews::view).sorted(Comparator.comparing(ProductView::nome)).toList());
    model.addAttribute("fotosPrincipais",photos.primaryIds(Photo.OwnerType.ITEM));model.addAttribute("fabricantes",catalog.manufacturers());
    model.addAttribute("categorias",telas.categorias());
    return "estoque";
  }
  /** Planilha com todos os itens (ativos e inativos), saldo e valor em estoque. */
  @GetMapping("/estoque/exportar.csv") public org.springframework.http.ResponseEntity<byte[]> exportStock(){
    Map<Long,String> apelidos=new ApelidosNasTelas(produtosRepo).apelidos();
    var linhas=dashboard.execute().products().stream().map(TelaViews::view).sorted(Comparator.comparing(ProductView::nome,String.CASE_INSENSITIVE_ORDER)).map(p->Arrays.<Object>asList(
      p.codigo(),p.nome(),apelidos.get(p.id()),p.fabricante(),p.categoria(),new Formats().kind(p.tipoItem()),p.unidade(),p.estoqueAtual(),p.estoqueMinimo(),p.repor()?"Sim":"Não",
      p.custoMedio(),p.estoqueAtual().multiply(p.custoMedio()).setScale(2,java.math.RoundingMode.HALF_UP),p.controlaSerie()?"Sim":"Não",p.ativo()?"Sim":"Não")).toList();
    return Csv.arquivo("estoque-"+LocalDate.now()+".csv",List.of("Código","Nome","Outros nomes","Fabricante","Categoria","Tipo","Unidade","Saldo","Nível mínimo","Repor","Custo médio","Valor em estoque","Controla série","Ativo"),linhas);
  }
  @GetMapping("/estoque/{id}") public String item(@PathVariable Long id,Model model){
    var data=dashboard.execute(); Map<Long,ProductView> products=productsById(data.products());
    ProductView p=Optional.ofNullable(products.get(id)).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
    model.addAttribute("pagina","estoque");model.addAttribute("p",p);
    Map<Long,String> modelos=telas.nomesModelos();Map<Long,String> motivosNomes=telas.nomesMotivos();
    model.addAttribute("movimentos",data.movements().stream().filter(m->m.productId().equals(id)).limit(30).map(m->movementView(m,p,modelos,motivosNomes)).toList());
    model.addAttribute("fotos",photos.of(new Photo.Owner(Photo.OwnerType.ITEM,id)));
    model.addAttribute("fabricantes",catalog.manufacturers());model.addAttribute("categorias",telas.categorias());
    model.addAttribute("tiposItem",ItemKind.values());model.addAttribute("motivosEntrada",telas.motivos(MovementType.ENTRADA));
    model.addAttribute("modelos",gerenciarModelo.listar(id));
    var unidadesDoProduto=unidades.findByProdutoIdOrderByNumeroSerieAsc(id);
    model.addAttribute("unidades",unidadesDoProduto);
    model.addAttribute("fotosPorUnidade",unidadesDoProduto.stream().collect(Collectors.toMap(UnidadeSerializadaJpaEntity::getId,u->fotosUnidades.findByUnidadeIdOrderByEnviadaEmDesc(u.getId()))));
    model.addAttribute("funcionarios",telas.nomesFuncionariosAtivos());
    return "item";
  }

  @GetMapping("/produtos/novo") public String newProductPage(Model model){model.addAttribute("pagina","estoque");model.addAttribute("fabricantes",catalog.manufacturers());model.addAttribute("categorias",telas.categorias());model.addAttribute("funcionarios",telas.nomesFuncionariosAtivos());return "produto-novo";}
  /** Cadastro e saldo inicial (com séries) numa só transação: se a entrada falhar, o item também não fica cadastrado. */
  @PostMapping("/produtos/novo") public String createProductWithStock(@ModelAttribute ProductForm form,@RequestParam(required=false) BigDecimal quantidade,@RequestParam(required=false) String custo,@RequestParam(required=false) String series,
                                                                      @RequestParam(required=false) String responsavel,@RequestParam LocalDate data,@RequestParam LocalTime hora,@RequestParam(defaultValue="false") boolean continuar,
                                                                      @RequestParam(required=false) String apelidos,RedirectAttributes flash){
    Long[] id=new Long[1];
    run(flash,"/estoque","Item cadastrado.",()->tx.execute(st->{
      Product p=createProduct.execute(form.command());id[0]=p.id();produtosRepo.definirApelidos(p.id(),ApelidosNasTelas.normalizar(apelidos));
      if(quantidade!=null&&quantidade.signum()>0){
        var linha=new MovimentarLoteUseCase.Linha(p.id(),null,quantidade,custo==null||custo.isBlank()?null:new BigDecimal(custo.replace(",",".")),series==null||series.isBlank()?List.of():Arrays.asList(series.split("[\r\n,;]+")));
        lote.executar(new MovimentarLoteUseCase.Command(MovementType.ENTRADA,MovementReason.AJUSTE_MANUAL,LocalDateTime.of(data,hora),responsavel,null,null,"Saldo inicial no cadastro",List.of(linha)));
      }
      return p;
    }));
    if(flash.getFlashAttributes().containsKey("erro"))return "redirect:/produtos/novo";
    return continuar?"redirect:/produtos/novo":"redirect:/estoque/"+id[0];
  }
  @PostMapping("/produtos") public String createProduct(@ModelAttribute ProductForm form,RedirectAttributes flash){return run(flash,"/estoque","Item cadastrado.",()->createProduct.execute(form.command()));}
  @PostMapping("/produtos/{id}") public String updateProduct(@PathVariable Long id,@ModelAttribute ProductForm form,@RequestParam(required=false) String apelidos,HttpSession sessao,RedirectAttributes flash){
    return run(flash,"/estoque/"+id,"Cadastro do item atualizado.",()->{
      var antigo=dashboard.execute().products().stream().filter(p->p.id().equals(id)).findFirst().orElseThrow();Long usuario=(Long)sessao.getAttribute("usuarioId");
      auditoria.registrar(usuario,"produto",id,"codigo",antigo.sku(),form.codigo());
      auditoria.registrar(usuario,"produto",id,"nome",antigo.name(),form.nome());
      auditoria.registrar(usuario,"produto",id,"categoria",antigo.category(),form.categoria());
      auditoria.registrar(usuario,"produto",id,"unidade",antigo.unit(),form.unidade());
      auditoria.registrar(usuario,"produto",id,"estoque_minimo",antigo.minimumStock().toString(),String.valueOf(form.estoqueMinimo()));
      auditoria.registrar(usuario,"produto",id,"tipo_item",antigo.kind().name(),String.valueOf(form.tipoItem()));
      auditoria.registrar(usuario,"produto",id,"controla_serie",String.valueOf(antigo.serialized()),String.valueOf(Boolean.TRUE.equals(form.controlaSerie())));
      if(apelidos!=null)produtosRepo.definirApelidos(id,ApelidosNasTelas.normalizar(apelidos));
      return gerenciarProduto.atualizar(id,new GerenciarProdutoUseCase.Dados(form.codigo(),form.nome(),form.categoria(),form.unidade(),form.estoqueMinimo(),form.tipoItem(),Boolean.TRUE.equals(form.controlaSerie()),form.fabricante()));
    });
  }
  @PostMapping("/produtos/{id}/desativar") public String deactivateProduct(@PathVariable Long id,HttpSession sessao,RedirectAttributes flash){return run(flash,"/estoque/"+id,"Item desativado. O histórico foi preservado.",()->{auditoria.registrar((Long)sessao.getAttribute("usuarioId"),"produto",id,"ativo","true","false");return gerenciarProduto.desativar(id);});}
  @PostMapping("/produtos/{id}/reativar") public String activateProduct(@PathVariable Long id,HttpSession sessao,RedirectAttributes flash){return run(flash,"/estoque/"+id,"Item reativado.",()->{auditoria.registrar((Long)sessao.getAttribute("usuarioId"),"produto",id,"ativo","false","true");return gerenciarProduto.reativar(id);});}
  @PostMapping("/produtos/{produtoId}/modelos") public String createModel(@PathVariable Long produtoId,@RequestParam String nome,@RequestParam(required=false) String descricao,RedirectAttributes flash){return run(flash,"/estoque/"+produtoId,"Modelo cadastrado.",()->gerenciarModelo.criar(produtoId,nome,descricao));}
  @PostMapping("/modelos/{id}") public String updateModel(@PathVariable Long id,@RequestParam Long produtoId,@RequestParam String nome,@RequestParam(required=false) String descricao,RedirectAttributes flash){return run(flash,"/estoque/"+produtoId,"Modelo atualizado.",()->gerenciarModelo.atualizar(id,nome,descricao));}
  @PostMapping("/estoque/{id}/saldo") public String adjustBalance(@PathVariable Long id,@ModelAttribute SaldoForm form,HttpSession sessao,RedirectAttributes flash){
    return run(flash,"/estoque/"+id,"Saldo ajustado e movimento registrado.",()->{
      var produto=dashboard.execute().products().stream().filter(p->p.id().equals(id)).findFirst().orElseThrow();
      var anterior=form.modeloId()==null?produto.stockOnHand():gerenciarModelo.listar(id).stream().filter(m->m.id().equals(form.modeloId())).findFirst().orElseThrow().estoqueAtual();
      auditoria.registrar((Long)sessao.getAttribute("usuarioId"),form.modeloId()==null?"produto":"modelo_produto",form.modeloId()==null?id:form.modeloId(),"estoque_atual",anterior.toString(),String.valueOf(form.saldoDesejado()));
      return ajustarSaldo.ajustar(new AjustarSaldoUseCase.Command(id,form.modeloId(),form.saldoDesejado(),form.data(),form.hora(),form.responsavel(),form.observacao()));
    });
  }

  /** Entrada pela página do item: quantidade ou números de série (a quantidade acompanha), lançada como lote de um item. */
  @PostMapping("/estoque/{id}/entrada") public String addStock(@PathVariable Long id,@RequestParam(required=false) Long motivoId,@RequestParam(required=false) BigDecimal quantidade,@RequestParam(required=false) Long modeloId,@RequestParam(required=false) String custo,
                                                         @RequestParam(required=false) String series,@RequestParam String responsavel,@RequestParam LocalDate data,@RequestParam LocalTime hora,@RequestParam(required=false) String documento,RedirectAttributes flash){
    var linha=new MovimentarLoteUseCase.Linha(id,modeloId,quantidade,custo==null||custo.isBlank()?null:new BigDecimal(custo.replace(",",".")),series==null||series.isBlank()?List.of():Arrays.asList(series.split("[\r\n,;]+")));
    return run(flash,"/estoque/"+id,"Entrada registrada.",()->{var motivo=telas.motivo(motivoId,MovementType.ENTRADA);var feitos=lote.executar(new MovimentarLoteUseCase.Command(MovementType.ENTRADA,motivo.getBase(),LocalDateTime.of(data,hora),responsavel,null,documento,null,List.of(linha)));telas.nomearMotivo(feitos,motivo.getNome());return feitos;});
  }

  public record ProductForm(String codigo,String nome,String categoria,String unidade,BigDecimal estoqueMinimo,ItemKind tipoItem,Boolean controlaSerie,String fabricante){
    CreateProductUseCase.Command command(){return new CreateProductUseCase.Command(codigo,nome,categoria,unidade,estoqueMinimo,tipoItem,Boolean.TRUE.equals(controlaSerie),fabricante);}
  }
  public record SaldoForm(Long modeloId,BigDecimal saldoDesejado,LocalDate data,LocalTime hora,String responsavel,String observacao){}
}

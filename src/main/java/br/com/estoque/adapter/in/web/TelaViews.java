package br.com.estoque.adapter.in.web;

import br.com.estoque.adapter.out.persistence.SpringDataUnidadeSerializadaRepository;
import br.com.estoque.application.port.in.*;
import br.com.estoque.domain.catalog.*;
import br.com.estoque.domain.fieldservice.ReferenciaFotoItemAtendimento;
import br.com.estoque.domain.inventory.*;
import br.com.estoque.domain.media.Photo;
import br.com.estoque.domain.people.*;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Modelos de tela compartilhados pelos controllers: transformam resultados do domínio no que as páginas exibem. */
@Component
public class TelaViews {
  private final GetDashboardUseCase dashboard;
  private final ManageRegistryUseCase registry;
  private final FieldServiceUseCase fieldService;
  private final PhotoUseCase photos;
  private final GerenciarModeloProdutoUseCase gerenciarModelo;
  private final SpringDataUnidadeSerializadaRepository unidades;
  private final CatalogQuery catalog;
  private final br.com.estoque.adapter.out.persistence.SpringDataCategoriaRepository categoriasRepo;
  private final br.com.estoque.adapter.out.persistence.SpringDataMotivoMovimentoRepository motivosRepo;
  private final br.com.estoque.adapter.out.persistence.SpringDataMovementRepository movimentosJpa;

  public TelaViews(GetDashboardUseCase dashboard,ManageRegistryUseCase registry,FieldServiceUseCase fieldService,PhotoUseCase photos,
                   GerenciarModeloProdutoUseCase gerenciarModelo,SpringDataUnidadeSerializadaRepository unidades,CatalogQuery catalog,br.com.estoque.adapter.out.persistence.SpringDataCategoriaRepository categoriasRepo,
                   br.com.estoque.adapter.out.persistence.SpringDataMotivoMovimentoRepository motivosRepo,br.com.estoque.adapter.out.persistence.SpringDataMovementRepository movimentosJpa){
    this.dashboard=dashboard;this.registry=registry;this.fieldService=fieldService;this.photos=photos;this.gerenciarModelo=gerenciarModelo;this.unidades=unidades;this.catalog=catalog;this.categoriasRepo=categoriasRepo;this.motivosRepo=motivosRepo;this.movimentosJpa=movimentosJpa;
  }

  /** Todos os itens por id, a partir do painel atual. */
  Map<Long,ProductView> produtos(){return productsById(dashboard.execute().products());}
  static Map<Long,ProductView> productsById(List<Product> products){return products.stream().map(TelaViews::view).collect(Collectors.toMap(ProductView::id,Function.identity()));}
  static List<ProductView> ativosPorNome(Map<Long,ProductView> products){return products.values().stream().filter(ProductView::ativo).sorted(Comparator.comparing(ProductView::nome)).toList();}
  /** Categorias cadastradas mais as que algum item já usa: a lista de escolha do cadastro e do filtro. */
  List<String> categorias(){return java.util.stream.Stream.concat(categoriasRepo.findAll().stream().map(c->c.getNome()),catalog.products().stream().map(Product::category)).filter(Objects::nonNull).map(String::trim).filter(c->!c.isEmpty()).collect(Collectors.toMap(String::toLowerCase,c->c,(a,b)->a)).values().stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();}
  List<Employee> funcionariosAtivos(){return registry.employees().stream().filter(Employee::active).sorted(Comparator.comparing(Employee::name)).toList();}
  List<String> nomesFuncionariosAtivos(){return funcionariosAtivos().stream().map(Employee::name).toList();}

  List<CallView> callViews(Map<Long,ProductView> products){
    Map<Long,Employee> employees=registry.employees().stream().collect(Collectors.toMap(Employee::id,Function.identity()));
    Map<Long,Client> clients=registry.clients().stream().collect(Collectors.toMap(Client::id,Function.identity()));
    return fieldService.all().stream().map(c->new CallView(c.id(),employees.get(c.employeeId()),c.employeeIds().stream().map(employees::get).filter(Objects::nonNull).toList(),clients.get(c.clientId()),c.tipo(),c.dataAtendimento(),c.description(),c.openedAt(),c.closedAt(),c.isOpen(),
      c.items().stream().map(i->{
        var dono=new ReferenciaFotoItemAtendimento(c.id(),i.productId()).idDonoArmazenamento();
        return new CallItemView(products.get(i.productId()),i.assignedEmployeeId()==null?null:employees.get(i.assignedEmployeeId()),i.withdrawn(),i.returned(),i.used(),i.pending(),
          photos.of(new Photo.Owner(Photo.OwnerType.RETIRADA,dono)),photos.of(new Photo.Owner(Photo.OwnerType.DEVOLUCAO,dono)));
      }).toList())).toList();
  }
  static List<HoldingView> holdings(List<CallView> calls){return calls.stream().flatMap(c->c.itens().stream().filter(i->i.pendente().signum()>0).map(i->new HoldingView(c,i))).toList();}
  static EmployeeView employeeView(Employee e,List<CallView> calls){
    List<CallView> open=calls.stream().filter(c->c.aberto()&&c.temTecnico(e.id())).toList(); // calls already newest first
    return new EmployeeView(e.id(),e.name(),e.phone(),e.active(),e.tecnico(),open.isEmpty()?null:open.get(0),holdings(calls.stream().filter(c->c.temTecnico(e.id())).toList()));
  }
  static ProductView view(Product p){return new ProductView(p.id(),p.sku(),p.name(),p.category(),p.unit(),p.stockOnHand(),p.minimumStock(),p.active(),p.kind(),p.serialized(),p.averageCost(),p.manufacturer()==null?null:p.manufacturer().name());}
  Map<Long,String> nomesModelos(){return gerenciarModelo.listarTodos().stream().collect(Collectors.toMap(ModeloProduto::id,ModeloProduto::nome,(a,b)->a));}
  static MovementView movementView(StockMovement m,ProductView p,Map<Long,String> modelos,Map<Long,String> motivos){
    Long atendimento=null;
    if(m.document()!=null&&m.document().startsWith("Atendimento #")){try{atendimento=Long.valueOf(m.document().substring("Atendimento #".length()).trim());}catch(NumberFormatException ignored){}}
    return new MovementView(m.id(),m.type(),m.reason(),m.quantity(),m.responsible(),m.employee(),m.originDestination(),m.document(),m.note(),m.occurredAt(),m.condition(),p,m.modeloId()==null?null:modelos.get(m.modeloId()),atendimento,motivos.get(m.id()));
  }
  /** Motivos em uso de um tipo (Entrada/Saída), para os selects dos formulários. */
  List<br.com.estoque.adapter.out.persistence.MotivoMovimentoJpaEntity> motivos(MovementType tipo){return motivosRepo.findByAtivoTrueAndTipoOrderByNomeAsc(tipo);}
  List<br.com.estoque.adapter.out.persistence.MotivoMovimentoJpaEntity> motivosAtivos(){return motivosRepo.findByAtivoTrueOrderByNomeAsc();}
  /** Motivo escolhido no formulário; precisa estar em uso e combinar com o tipo da movimentação. */
  br.com.estoque.adapter.out.persistence.MotivoMovimentoJpaEntity motivo(Long id,MovementType tipo){
    var m=id==null?null:motivosRepo.findById(id).orElse(null);
    if(m==null||!m.isAtivo())throw new IllegalArgumentException("Selecione o motivo.");
    if(tipo!=null&&m.getTipo()!=tipo)throw new IllegalArgumentException("O motivo "+m.getNome()+" não é de "+(tipo==MovementType.ENTRADA?"entrada.":"saída."));
    return m;
  }
  /** Grava o nome do motivo escolhido nas movimentações recém-lançadas. */
  void nomearMotivo(java.util.Collection<StockMovement> feitos,String nome){var ids=feitos.stream().map(StockMovement::id).filter(Objects::nonNull).toList();if(!ids.isEmpty())movimentosJpa.nomearMotivo(ids,nome);}
  /** Nomes que aparecem na coluna Motivo: os cadastrados e os do sistema (técnico, atendimento, NF-e). */
  List<String> nomesMotivoFiltro(){
    var fmt=new Formats();
    return java.util.stream.Stream.concat(motivosRepo.findAll().stream().map(m->m.getNome()),Arrays.stream(MovementReason.values()).filter(r->r!=MovementReason.LEGADO).map(fmt::reason))
      .collect(Collectors.toMap(String::toLowerCase,n->n,(a,b)->a)).values().stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();
  }
  Map<Long,String> nomesMotivos(){return movimentosJpa.nomesDeMotivo().stream().collect(Collectors.toMap(r->(Long)r[0],r->(String)r[1],(a,b)->a));}
  /** Números de série em estoque por item, separados por espaço (para a tela sugerir). */
  Map<Long,String> seriesEmEstoque(){return unidades.findAll().stream().filter(u->"EM_ESTOQUE".equals(u.getSituacao())).collect(Collectors.groupingBy(u->u.getProdutoId(),Collectors.mapping(u->u.getNumeroSerie(),Collectors.joining(" "))));}

  public record ProductView(Long id,String codigo,String nome,String categoria,String unidade,BigDecimal estoqueAtual,BigDecimal estoqueMinimo,boolean ativo,ItemKind tipoItem,boolean controlaSerie,BigDecimal custoMedio,String fabricante){
    /** Nome usado nas listas de seleção: "ID FACE — CONTROL ID". */
    public String nomeCompleto(){return fabricante==null?nome:nome+" — "+fabricante;}
    public boolean repor(){return estoqueAtual.compareTo(estoqueMinimo)<=0;}
  }
  public record MovementView(Long id,MovementType tipo,MovementReason motivo,BigDecimal quantidade,String responsavel,String funcionario,String origemDestino,String documento,String observacao,LocalDateTime realizadoEm,ItemCondition condicao,ProductView produto,String modelo,Long atendimentoId,String motivoNome){}
  public record EmployeeView(Long id,String nome,String telefone,boolean ativo,boolean tecnico,CallView atendimentoAtual,List<HoldingView> emPosse){}
  public record CallItemView(ProductView produto,Employee responsavelPosse,BigDecimal retirado,BigDecimal devolvido,BigDecimal usado,BigDecimal pendente,List<Photo> fotosSaida,List<Photo> fotosDevolucao){}
  public record CallView(Long id,Employee funcionario,List<Employee> equipe,Client cliente,String tipo,LocalDate dataAtendimento,String descricao,LocalDateTime abertoEm,LocalDateTime encerradoEm,boolean aberto,List<CallItemView> itens){
    public BigDecimal pendente(){return itens.stream().map(CallItemView::pendente).reduce(BigDecimal.ZERO,BigDecimal::add);}
    /** "Arthur, Bruno e Carla" */
    public String nomes(){List<String> n=equipe.stream().map(Employee::name).toList();return n.size()<2?String.join("",n):String.join(", ",n.subList(0,n.size()-1))+" e "+n.get(n.size()-1);}
    public boolean temTecnico(Long id){return equipe.stream().anyMatch(e->e.id().equals(id));}
  }
  public record HoldingView(CallView atendimento,CallItemView item){}
}

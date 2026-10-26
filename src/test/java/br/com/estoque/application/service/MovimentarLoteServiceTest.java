package br.com.estoque.application.service;

import br.com.estoque.application.inventory.StockLedger;
import br.com.estoque.application.port.in.MovimentarLoteUseCase.*;
import br.com.estoque.application.port.out.*;
import br.com.estoque.domain.catalog.*;
import br.com.estoque.domain.inventory.*;
import br.com.estoque.domain.people.Employee;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Lote de entrada/saída com portas em memória. */
class MovimentarLoteServiceTest {
  final List<StockLedger.Entry> posted=new ArrayList<>();
  final Map<String,String> situacao=new LinkedHashMap<>(); // "produto|serie" -> situação
  final List<String> chaves=new ArrayList<>();
  final Map<Long,Product> products=Map.of(
    1L,Product.restore(1L,"ELT","Eletroímã",null,"UN",new BigDecimal("5"),BigDecimal.ZERO,true,ItemKind.EQUIPAMENTO,true,BigDecimal.ZERO,null),
    2L,Product.restore(2L,"CAB","Cabo",null,"M",new BigDecimal("100"),BigDecimal.ZERO,true,ItemKind.PECA,false,BigDecimal.ZERO,null));

  final UnidadeSerieRepositoryPort unidadesMem=new UnidadeSerieRepositoryPort(){
      public Optional<Long> buscar(Long p,String s){int i=chaves.indexOf(p+"|"+s);return i<0?Optional.empty():Optional.of((long)i);}
      public String situacao(Long id){return situacao.get(chaves.get(id.intValue()));}
      public void cadastrar(Long p,Long m,String s){chaves.add(p+"|"+s);situacao.put(p+"|"+s,"EM_ESTOQUE");}
      public void definirSituacao(Long id,String s){situacao.put(chaves.get(id.intValue()),s);}};

  final MovimentarLoteService service=new MovimentarLoteService(
    e->{posted.add(e);return null;},
    new ProductRepositoryPort(){
      public Optional<Product> findById(Long id){return Optional.ofNullable(products.get(id));}
      public List<Product> findAll(){return List.copyOf(products.values());}
      public Product save(Product p){return p;} public boolean existsBySku(String s){return false;} public long countActive(){return 2;}},
    new ModeloProdutoRepositoryPort(){
      final ModeloProduto pro=ModeloProduto.restaurar(7L,2L,"Cat6",null,null,BigDecimal.TEN,true);
      public Optional<ModeloProduto> findById(Long id){return id==7L?Optional.of(pro):Optional.empty();}
      public List<ModeloProduto> findByProdutoId(Long p){return p==2L?List.of(pro):List.of();}
      public List<ModeloProduto> findAll(){return List.of(pro);} public ModeloProduto save(ModeloProduto m){return m;}
      public boolean existsByProdutoIdAndNomeIgnoreCase(Long p,String n,Long i){return false;}},
    unidadesMem,
    new EmployeeRepositoryPort(){
      public List<Employee> findAll(){return List.of(new Employee(1L,"CAIO",null,true,false));} public Employee save(Employee e){return e;}
      public Optional<Employee> findById(Long id){return Optional.empty();}},
    new TransactionBoundary(){public <T> T required(java.util.function.Supplier<T> work){return work.get();}});

  final LocalDateTime quando=LocalDateTime.of(2026,10,23,14,0);
  Command cmd(MovementType t,MovementReason r,Linha... l){return new Command(t,r,quando,"CAIO","Cliente X","Pacote 1",null,List.of(l));}

  @Test void entradaCadastraSeriesESaidaBaixa(){
    service.executar(cmd(MovementType.ENTRADA,MovementReason.COMPRA,new Linha(1L,null,new BigDecimal("2"),null,List.of("a1","A2")),new Linha(2L,7L,new BigDecimal("30"),new BigDecimal("2.50"),List.of())));
    assertEquals(2,posted.size());
    assertEquals(quando,posted.get(0).occurredAt());
    assertEquals(7L,posted.get(1).modeloId());
    assertEquals(new BigDecimal("2.50"),posted.get(1).unitCost());
    assertEquals("EM_ESTOQUE",situacao.get("1|A1"));

    service.executar(cmd(MovementType.SAIDA,MovementReason.VENDA,new Linha(1L,null,new BigDecimal("1"),null,List.of("A1"))));
    assertEquals("FORA_DO_ESTOQUE",situacao.get("1|A1"));
    assertEquals("EM_ESTOQUE",situacao.get("1|A2"));

    // A mesma unidade volta: reaproveita o cadastro.
    service.executar(cmd(MovementType.ENTRADA,MovementReason.DEVOLUCAO,new Linha(1L,null,BigDecimal.ONE,null,List.of("A1"))));
    assertEquals("EM_ESTOQUE",situacao.get("1|A1"));
    assertEquals(2,chaves.size());
  }

  @Test void recusaQuantidadeDiferenteDasSeries(){
    var e=assertThrows(IllegalArgumentException.class,()->service.executar(cmd(MovementType.ENTRADA,MovementReason.COMPRA,new Linha(1L,null,new BigDecimal("3"),null,List.of("B1")))));
    assertTrue(e.getMessage().contains("informe 3"));
    assertTrue(posted.isEmpty());
  }

  @Test void recusaSerieRepetidaJaEmEstoqueOuInexistente(){
    assertThrows(IllegalArgumentException.class,()->service.executar(cmd(MovementType.ENTRADA,MovementReason.COMPRA,new Linha(1L,null,new BigDecimal("2"),null,List.of("C1","c1")))));
    service.executar(cmd(MovementType.ENTRADA,MovementReason.COMPRA,new Linha(1L,null,BigDecimal.ONE,null,List.of("C1"))));
    assertThrows(IllegalArgumentException.class,()->service.executar(cmd(MovementType.ENTRADA,MovementReason.COMPRA,new Linha(1L,null,BigDecimal.ONE,null,List.of("C1")))));
    assertThrows(IllegalArgumentException.class,()->service.executar(cmd(MovementType.SAIDA,MovementReason.VENDA,new Linha(1L,null,BigDecimal.ONE,null,List.of("ZZ")))));
  }

  @Test void exigeModeloECustoSoNaEntrada(){
    var e=assertThrows(IllegalArgumentException.class,()->service.executar(cmd(MovementType.ENTRADA,MovementReason.COMPRA,new Linha(2L,null,BigDecimal.ONE,null,List.of()))));
    assertTrue(e.getMessage().contains("modelo"));
    assertThrows(IllegalArgumentException.class,()->service.executar(cmd(MovementType.SAIDA,MovementReason.VENDA,new Linha(2L,7L,BigDecimal.ONE,BigDecimal.ONE,List.of()))));
  }

  @Test void conferenciaDoAtendimentoExigeSituacaoCerta(){
    service.executar(cmd(MovementType.ENTRADA,MovementReason.COMPRA,new Linha(1L,null,new BigDecimal("2"),null,List.of("D1","D2"))));
    Product p=products.get(1L);
    assertEquals(2,ConferenciaSeries.conferir(unidadesMem,p,new BigDecimal("2"),List.of("D1","D2"),"EM_ESTOQUE").size());
    var e=assertThrows(IllegalArgumentException.class,()->ConferenciaSeries.conferir(unidadesMem,p,BigDecimal.ONE,List.of("D1"),"EM_ATENDIMENTO"));
    assertTrue(e.getMessage().contains("em estoque"));
    assertThrows(IllegalArgumentException.class,()->ConferenciaSeries.conferir(unidadesMem,p,new BigDecimal("2"),List.of("D1"),"EM_ESTOQUE"));
    // Unidade com o técnico não pode reentrar pelo recebimento manual.
    unidadesMem.definirSituacao(unidadesMem.buscar(1L,"D1").orElseThrow(),"EM_ATENDIMENTO");
    assertThrows(IllegalArgumentException.class,()->service.executar(cmd(MovementType.ENTRADA,MovementReason.DEVOLUCAO,new Linha(1L,null,BigDecimal.ONE,null,List.of("D1")))));
  }

  @Test void bloqueiaRetiradaDeTecnico(){
    assertThrows(IllegalArgumentException.class,()->service.executar(cmd(MovementType.SAIDA,MovementReason.RETIRADA_FUNCIONARIO,new Linha(2L,7L,BigDecimal.ONE,null,List.of()))));
  }
}

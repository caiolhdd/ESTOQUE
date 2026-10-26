package br.com.estoque.application.service;
import br.com.estoque.application.inventory.StockLedger; import br.com.estoque.application.port.in.MovimentarLoteUseCase; import br.com.estoque.application.port.out.*; import br.com.estoque.domain.catalog.Product; import br.com.estoque.domain.inventory.*; import br.com.estoque.domain.people.Employee;
import java.util.*;
/** Tudo ou nada: se uma linha falhar, nenhuma movimentação do lote é gravada. */
public final class MovimentarLoteService implements MovimentarLoteUseCase {
  private final StockLedger ledger; private final ProductRepositoryPort produtos; private final ModeloProdutoRepositoryPort modelos; private final UnidadeSerieRepositoryPort unidades; private final EmployeeRepositoryPort funcionarios; private final TransactionBoundary transacoes;
  public MovimentarLoteService(StockLedger ledger,ProductRepositoryPort produtos,ModeloProdutoRepositoryPort modelos,UnidadeSerieRepositoryPort unidades,EmployeeRepositoryPort funcionarios,TransactionBoundary transacoes){this.ledger=ledger;this.produtos=produtos;this.modelos=modelos;this.unidades=unidades;this.funcionarios=funcionarios;this.transacoes=transacoes;}
  @Override public List<StockMovement> executar(Command c){return transacoes.required(()->{
    if(c==null||c.tipo()==null)throw new IllegalArgumentException("Informe se é entrada ou saída.");
    if(c.motivo()==null||c.motivo()==MovementReason.LEGADO)throw new IllegalArgumentException("Selecione o motivo.");
    if(StockMovement.involvesEmployee(c.motivo()))throw new IllegalArgumentException("Saída ou devolução de técnico: use Entregas a técnicos ou Atendimentos.");
    if(c.quando()==null)throw new IllegalArgumentException("Informe data e hora.");
    List<Linha> linhas=c.linhas()==null?List.of():c.linhas().stream().filter(l->l.produtoId()!=null).toList();
    if(linhas.isEmpty())throw new IllegalArgumentException("Adicione pelo menos um item.");
    String responsavel=funcionario(c.responsavel());
    Set<String> vistas=new HashSet<>();List<StockMovement> feitos=new ArrayList<>();
    for(Linha l:linhas){
      Product p=produtos.findById(l.produtoId()).orElseThrow(()->new IllegalArgumentException("Item não encontrado."));
      if(l.quantidade()==null||l.quantidade().signum()<=0)throw new IllegalArgumentException("Informe a quantidade de "+p.name()+".");
      boolean temModelos=modelos.findByProdutoId(p.id()).stream().anyMatch(m->m.ativo());
      if(temModelos&&l.modeloId()==null)throw new IllegalArgumentException(p.name()+" tem modelos: selecione o modelo.");
      if(l.custoUnitario()!=null&&(c.tipo()!=MovementType.ENTRADA||l.custoUnitario().signum()<0))throw new IllegalArgumentException("Custo unitário só vale para entrada e não pode ser negativo.");
      List<String> series=l.series()==null?List.of():l.series().stream().map(s->s.trim().toUpperCase(Locale.ROOT)).filter(s->!s.isEmpty()).toList();
      List<Long> existentes=new ArrayList<>();
      if(p.serialized()){
        if(l.quantidade().stripTrailingZeros().scale()>0||l.quantidade().intValue()!=series.size())
          throw new IllegalArgumentException(p.name()+" controla número de série: informe "+l.quantidade().stripTrailingZeros().toPlainString()+" número(s), um por linha (foram "+series.size()+").");
        for(String s:series){
          if(!vistas.add(p.id()+"|"+s))throw new IllegalArgumentException("Número de série "+s+" repetido no lote.");
          Optional<Long> id=unidades.buscar(p.id(),s);
          if(c.tipo()==MovementType.ENTRADA){
            if(id.isPresent()&&!"FORA_DO_ESTOQUE".equals(unidades.situacao(id.get())))throw new IllegalArgumentException("O número de série "+s+" está "+ConferenciaSeries.rotulo(unidades.situacao(id.get()))+"; não pode entrar de novo por aqui.");
          }else{
            if(id.isEmpty())throw new IllegalArgumentException("O número de série "+s+" não está cadastrado em "+p.name()+".");
            if(! "EM_ESTOQUE".equals(unidades.situacao(id.get())))throw new IllegalArgumentException("O número de série "+s+" não está em estoque.");
          }
          id.ifPresent(existentes::add);
        }
      }else if(!series.isEmpty())throw new IllegalArgumentException(p.name()+" não controla número de série.");
      String obs=series.isEmpty()?c.observacao():(c.observacao()==null||c.observacao().isBlank()?"":c.observacao()+" · ")+"Séries: "+String.join(", ",series);
      feitos.add(ledger.post(new StockLedger.Entry(p.id(),l.modeloId(),c.tipo(),c.motivo(),l.quantidade(),l.custoUnitario(),responsavel,null,c.origemDestino(),c.documento(),obs,null,c.quando())));
      if(c.tipo()==MovementType.ENTRADA){
        // Unidade que já saiu e voltou reaproveita o cadastro (mantém fotos e histórico).
        existentes.forEach(id->unidades.definirSituacao(id,"EM_ESTOQUE"));
        for(String s:series)if(unidades.buscar(p.id(),s).isEmpty())unidades.cadastrar(p.id(),l.modeloId(),s);
      }else existentes.forEach(id->unidades.definirSituacao(id,"FORA_DO_ESTOQUE"));
    }
    return feitos;
  });}
  private String funcionario(String nome){
    if(nome==null||nome.isBlank())throw new IllegalArgumentException("Informe o responsável.");
    return funcionarios.findAll().stream().filter(e->e.name().equalsIgnoreCase(nome.trim())).findFirst().orElseThrow(()->new IllegalArgumentException("Funcionário não cadastrado: "+nome.trim()+". Cadastre em Funcionários antes.")).name();
  }
}

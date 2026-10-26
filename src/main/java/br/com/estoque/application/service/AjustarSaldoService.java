package br.com.estoque.application.service;

import br.com.estoque.application.inventory.StockLedger;
import br.com.estoque.application.port.in.AjustarSaldoUseCase;
import br.com.estoque.application.port.out.EmployeeRepositoryPort;
import br.com.estoque.application.port.out.ModeloProdutoRepositoryPort;
import br.com.estoque.application.port.out.ProductRepositoryPort;
import br.com.estoque.application.port.out.TransactionBoundary;
import br.com.estoque.domain.catalog.ModeloProduto;
import br.com.estoque.domain.catalog.Product;
import br.com.estoque.domain.inventory.*;
import br.com.estoque.domain.people.Employee;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class AjustarSaldoService implements AjustarSaldoUseCase {
  private final ProductRepositoryPort produtos; private final ModeloProdutoRepositoryPort modelos; private final StockLedger livro; private final EmployeeRepositoryPort funcionarios; private final TransactionBoundary transacoes;
  public AjustarSaldoService(ProductRepositoryPort produtos,ModeloProdutoRepositoryPort modelos,StockLedger livro,EmployeeRepositoryPort funcionarios,TransactionBoundary transacoes){this.produtos=produtos;this.modelos=modelos;this.livro=livro;this.funcionarios=funcionarios;this.transacoes=transacoes;}
  @Override public StockMovement ajustar(Command c){return transacoes.required(()->{
    if(c==null||c.produtoId()==null)throw new IllegalArgumentException("Produto é obrigatório.");
    if(c.saldoDesejado()==null||c.saldoDesejado().signum()<0)throw new IllegalArgumentException("Informe um saldo desejado válido.");
    Product produto=produtos.findById(c.produtoId()).orElseThrow(()->new IllegalArgumentException("Produto não encontrado."));
    List<ModeloProduto> ativos=modelos.findByProdutoId(produto.id()).stream().filter(ModeloProduto::ativo).toList();
    BigDecimal atual=produto.stockOnHand();
    if(c.modeloId()!=null){ModeloProduto modelo=modelos.findById(c.modeloId()).orElseThrow(()->new IllegalArgumentException("Modelo não encontrado."));if(!modelo.produtoId().equals(produto.id()))throw new IllegalArgumentException("O modelo não pertence ao produto.");if(!modelo.ativo())throw new IllegalArgumentException("Modelo inativo não aceita ajuste.");atual=modelo.estoqueAtual();}
    else if(!ativos.isEmpty())throw new IllegalArgumentException("Este produto possui modelos. Selecione o modelo do saldo que deseja ajustar.");
    BigDecimal diferenca=c.saldoDesejado().subtract(atual);if(diferenca.signum()==0)throw new IllegalArgumentException("O saldo já está neste valor.");
    String responsavel=funcionario(c.responsavel());LocalDateTime quando=LocalDateTime.of(c.data()==null?java.time.LocalDate.now():c.data(),c.hora()==null?java.time.LocalTime.now():c.hora());
    MovementType tipo=diferenca.signum()>0?MovementType.ENTRADA:MovementType.SAIDA;
    String referencia=c.modeloId()==null?"Ajuste de saldo":modelos.findById(c.modeloId()).map(ModeloProduto::nome).map(nome->"Ajuste de saldo do modelo "+nome).orElse("Ajuste de saldo do modelo #"+c.modeloId());
    return livro.post(new StockLedger.Entry(produto.id(),c.modeloId(),tipo,MovementReason.AJUSTE_MANUAL,diferenca.abs(),null,responsavel,null,"Estoque",referencia,c.observacao(),null,quando));
  });}
  private String funcionario(String nome){if(nome==null||nome.isBlank())throw new IllegalArgumentException("Informe o responsável.");return funcionarios.findAll().stream().filter(e->e.name().equalsIgnoreCase(nome.trim())).findFirst().orElseThrow(()->new IllegalArgumentException("Funcionário não cadastrado: "+nome.trim()+". Cadastre em Funcionários antes.")).name();}
}

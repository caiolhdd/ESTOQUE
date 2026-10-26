package br.com.estoque.application.service;
import br.com.estoque.application.inventory.StockLedger; import br.com.estoque.application.port.in.RegisterStockMovementUseCase; import br.com.estoque.application.port.out.*; import br.com.estoque.domain.inventory.*; import br.com.estoque.domain.people.Employee;
/** Movimento manual (compra avulsa, venda, perda, ajuste). Retirada/devolução de técnico só pelo atendimento. */
public final class RegisterStockMovementService implements RegisterStockMovementUseCase {
  private final StockLedger ledger; private final EmployeeRepositoryPort employees; private final TransactionBoundary transactions;
  public RegisterStockMovementService(StockLedger ledger,EmployeeRepositoryPort employees,TransactionBoundary transactions){this.ledger=ledger;this.employees=employees;this.transactions=transactions;}
  @Override public StockMovement execute(Command command){return transactions.required(()->{
    if(command==null)throw new IllegalArgumentException("Dados do movimento são obrigatórios.");
    if(command.reason()==MovementReason.LEGADO)throw new IllegalArgumentException("Selecione um motivo válido para o movimento.");
    if(StockMovement.involvesEmployee(command.reason()))throw new IllegalArgumentException("Saída ou devolução de técnico: use Entregas a técnicos ou Atendimentos.");
    String responsible=employee(command.responsible());
    return ledger.post(new StockLedger.Entry(command.productId(),command.type(),command.reason(),command.quantity(),null,responsible,command.employee(),command.originDestination(),command.document(),command.note(),command.condition()));
  });}
  /** O responsável é sempre um funcionário: usa o cadastrado com esse nome ou cadastra um novo. */
  private String employee(String name){
    if(name==null||name.isBlank())throw new IllegalArgumentException("Informe o responsável.");
    return employees.findAll().stream().filter(e->e.name().equalsIgnoreCase(name.trim())).findFirst()
      .orElseThrow(()->new IllegalArgumentException("Funcionário não cadastrado: "+name.trim()+". Cadastre em Funcionários antes.")).name();
  }
}

package br.com.estoque.application.service;
import br.com.estoque.application.inventory.StockLedger; import br.com.estoque.application.port.in.RegisterStockMovementUseCase; import br.com.estoque.application.port.out.TransactionBoundary; import br.com.estoque.domain.inventory.*;
/** Movimento manual (compra avulsa, venda, perda, ajuste). Retirada/devolução de técnico só pelo atendimento. */
public final class RegisterStockMovementService implements RegisterStockMovementUseCase {
  private final StockLedger ledger; private final TransactionBoundary transactions;
  public RegisterStockMovementService(StockLedger ledger,TransactionBoundary transactions){this.ledger=ledger;this.transactions=transactions;}
  @Override public StockMovement execute(Command command){return transactions.required(()->{
    if(command==null)throw new IllegalArgumentException("Dados do movimento são obrigatórios.");
    if(command.reason()==MovementReason.LEGADO)throw new IllegalArgumentException("Selecione um motivo válido para o movimento.");
    if(StockMovement.involvesEmployee(command.reason()))throw new IllegalArgumentException("Retirada e devolução de técnico são registradas no atendimento.");
    return ledger.post(new StockLedger.Entry(command.productId(),command.type(),command.reason(),command.quantity(),null,command.responsible(),command.employee(),command.originDestination(),command.document(),command.note()));
  });}
}

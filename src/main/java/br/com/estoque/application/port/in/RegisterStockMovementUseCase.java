package br.com.estoque.application.port.in;
import br.com.estoque.domain.inventory.*; import java.math.BigDecimal;
public interface RegisterStockMovementUseCase { StockMovement execute(Command command); record Command(Long productId,MovementType type,MovementReason reason,BigDecimal quantity,String responsible,String employee,String originDestination,String document,String note,ItemCondition condition){} }

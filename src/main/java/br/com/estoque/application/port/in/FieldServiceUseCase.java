package br.com.estoque.application.port.in;
import br.com.estoque.domain.fieldservice.ServiceCall; import java.math.BigDecimal; import java.util.List;
public interface FieldServiceUseCase {
  ServiceCall open(List<Long> employeeIds,Long clientId,String description);
  ServiceCall withdraw(Long callId,Long productId,BigDecimal quantity,String responsible);
  /** condition: DEFEITO quando a peça volta ruim do cliente; nulo quando não informado. */
  ServiceCall giveBack(Long callId,Long productId,BigDecimal quantity,String responsible,br.com.estoque.domain.inventory.ItemCondition condition);
  ServiceCall use(Long callId,Long productId,BigDecimal quantity);
  ServiceCall close(Long callId);
  List<ServiceCall> all();
}

package br.com.estoque.application.port.in;
import br.com.estoque.domain.fieldservice.ServiceCall; import java.math.BigDecimal; import java.util.List;
public interface FieldServiceUseCase {
  ServiceCall open(Long employeeId,Long clientId,String description);
  ServiceCall withdraw(Long callId,Long productId,BigDecimal quantity,String responsible);
  ServiceCall giveBack(Long callId,Long productId,BigDecimal quantity,String responsible);
  ServiceCall use(Long callId,Long productId,BigDecimal quantity);
  ServiceCall close(Long callId);
  List<ServiceCall> all();
}

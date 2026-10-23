package br.com.estoque.application.port.in;
import br.com.estoque.domain.fieldservice.ServiceCall; import java.math.BigDecimal; import java.time.LocalDateTime; import java.util.List;
public interface FieldServiceUseCase {
  ServiceCall open(List<Long> employeeIds,Long clientId,String description);
  ServiceCall withdraw(Long callId,Long productId,BigDecimal quantity,String responsible,LocalDateTime ocorridoEm);
  ServiceCall withdraw(Long callId,Long productId,BigDecimal quantity,String responsible,Long assignedEmployeeId,LocalDateTime ocorridoEm);
  /** condition: DEFEITO quando a peça volta ruim do cliente; nulo quando não informado. */
  ServiceCall giveBack(Long callId,Long productId,BigDecimal quantity,String responsible,br.com.estoque.domain.inventory.ItemCondition condition,LocalDateTime ocorridoEm);
  ServiceCall giveBack(Long callId,Long productId,BigDecimal quantity,String responsible,Long assignedEmployeeId,br.com.estoque.domain.inventory.ItemCondition condition,LocalDateTime ocorridoEm);
  /** Item com número de série: series lista exatamente as unidades que saem/voltam. */
  ServiceCall withdraw(Long callId,Long productId,BigDecimal quantity,String responsible,Long assignedEmployeeId,LocalDateTime ocorridoEm,java.util.List<String> series);
  ServiceCall giveBack(Long callId,Long productId,BigDecimal quantity,String responsible,Long assignedEmployeeId,br.com.estoque.domain.inventory.ItemCondition condition,LocalDateTime ocorridoEm,java.util.List<String> series);
  ServiceCall editarDevolucao(Long callId,Long productId,BigDecimal novaQuantidade,String responsible,br.com.estoque.domain.inventory.ItemCondition condition);
  ServiceCall use(Long callId,Long productId,BigDecimal quantity);
  ServiceCall use(Long callId,Long productId,BigDecimal quantity,Long assignedEmployeeId);
  ServiceCall close(Long callId);
  ServiceCall reopen(Long callId);
  ServiceCall editarDados(Long callId,java.time.LocalDate dataAtendimento,String tipo);
  List<ServiceCall> all();
}

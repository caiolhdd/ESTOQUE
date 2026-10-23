package br.com.estoque.application.port.in;
import br.com.estoque.domain.fieldservice.ServiceCall; import java.math.BigDecimal; import java.util.List;
/** "Arthur saiu para o cliente X levando as ferramentas x, y e as peças a, b": abre o atendimento e registra as retiradas de uma vez. */
public interface DispatchTechnicianUseCase {
  record Item(Long productId,BigDecimal quantity){}
  record Command(List<Long> employeeIds,Long clientId,java.time.LocalDate dataAtendimento,String tipo,String description,String responsible,List<Item> items){}
  ServiceCall dispatch(Command command);
}

package br.com.estoque.application.port.in;
import br.com.estoque.domain.inventory.*; import java.math.BigDecimal; import java.time.LocalDateTime; import java.util.List;
/** Entrada (recebimento manual) ou saída de vários itens de uma vez, na mesma data/hora e documento. */
public interface MovimentarLoteUseCase {
  List<StockMovement> executar(Command command);
  /** modeloId obrigatório quando o item tem modelos; custoUnitario só na entrada (atualiza o custo médio). */
  record Linha(Long produtoId,Long modeloId,BigDecimal quantidade,BigDecimal custoUnitario,List<String> series){}
  record Command(MovementType tipo,MovementReason motivo,LocalDateTime quando,String responsavel,String origemDestino,String documento,String observacao,List<Linha> linhas){}
}

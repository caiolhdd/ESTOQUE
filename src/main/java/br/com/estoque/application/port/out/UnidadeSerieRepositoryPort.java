package br.com.estoque.application.port.out;
import java.util.Optional;
/** Unidades físicas identificadas por número de série. */
public interface UnidadeSerieRepositoryPort {
  /** Id da unidade com esse número no item, em qualquer situação. */
  Optional<Long> buscar(Long produtoId,String numeroSerie);
  String situacao(Long unidadeId);
  void cadastrar(Long produtoId,Long modeloId,String numeroSerie);
  void definirSituacao(Long unidadeId,String situacao);
}

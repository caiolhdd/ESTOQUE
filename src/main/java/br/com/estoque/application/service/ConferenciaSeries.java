package br.com.estoque.application.service;
import br.com.estoque.application.port.out.UnidadeSerieRepositoryPort; import br.com.estoque.domain.catalog.Product;
import java.math.BigDecimal; import java.util.*;
/** Confere os números de série de uma movimentação de item serializado: um número por unidade, todos na situação esperada. */
final class ConferenciaSeries {
  private ConferenciaSeries(){}
  static List<String> normalizar(List<String> series){return series==null?List.of():series.stream().filter(Objects::nonNull).map(s->s.trim().toUpperCase(Locale.ROOT)).filter(s->!s.isEmpty()).toList();}
  /** Ids das unidades conferidas. Item sem série: exige lista vazia e devolve vazio. */
  static List<Long> conferir(UnidadeSerieRepositoryPort unidades,Product p,BigDecimal quantidade,List<String> series,String situacaoEsperada){
    if(!p.serialized()){if(!series.isEmpty())throw new IllegalArgumentException(p.name()+" não controla número de série.");return List.of();}
    if(quantidade==null||quantidade.stripTrailingZeros().scale()>0||quantidade.intValue()!=series.size())
      throw new IllegalArgumentException(p.name()+" controla número de série: informe "+(quantidade==null?"a quantidade e os":quantidade.stripTrailingZeros().toPlainString())+" número(s), um por linha (foram "+series.size()+").");
    if(new HashSet<>(series).size()!=series.size())throw new IllegalArgumentException("Há número de série repetido.");
    List<Long> ids=new ArrayList<>();
    for(String s:series){
      Long id=unidades.buscar(p.id(),s).orElseThrow(()->new IllegalArgumentException("O número de série "+s+" não está cadastrado em "+p.name()+"."));
      if(!situacaoEsperada.equals(unidades.situacao(id)))throw new IllegalArgumentException("O número de série "+s+" está como "+rotulo(unidades.situacao(id))+", não "+rotulo(situacaoEsperada)+".");
      ids.add(id);
    }
    return ids;
  }
  static String rotulo(String situacao){return switch(situacao==null?"":situacao){case "EM_ESTOQUE"->"em estoque";case "EM_ATENDIMENTO"->"com o técnico em atendimento";case "FORA_DO_ESTOQUE"->"fora do estoque";default->situacao;};}
}

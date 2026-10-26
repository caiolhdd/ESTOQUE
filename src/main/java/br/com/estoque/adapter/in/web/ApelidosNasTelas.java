package br.com.estoque.adapter.in.web;
import br.com.estoque.adapter.out.persistence.SpringDataProductRepository; import org.springframework.web.bind.annotation.ControllerAdvice; import org.springframework.web.bind.annotation.ModelAttribute; import java.util.Map; import java.util.stream.Collectors;
/** Outros nomes dos itens (id → "nome1, nome2") disponíveis como ${apelidos} nas telas que listam itens, para busca e listas de escolha. */
@ControllerAdvice(assignableTypes={EstoqueController.class,AtendimentoController.class,EntregaController.class,MovimentoController.class,RecebimentoController.class}) public class ApelidosNasTelas {
  private final SpringDataProductRepository produtos; public ApelidosNasTelas(SpringDataProductRepository produtos){this.produtos=produtos;}
  @ModelAttribute("apelidos") public Map<Long,String> apelidos(){return produtos.apelidos().stream().collect(Collectors.toMap(r->((Number)r[0]).longValue(),r->(String)r[1]));}
  /** "cabo pp,  fio , cabo pp" → "cabo pp, fio": sem vazios nem repetidos. */
  static String normalizar(String texto){
    if(texto==null)return null;
    var nomes=java.util.Arrays.stream(texto.split("[,;\\n]+")).map(String::trim).filter(s->!s.isEmpty()).collect(Collectors.toMap(String::toLowerCase,s->s,(a,b)->a,java.util.LinkedHashMap::new)).values();
    return nomes.isEmpty()?null:String.join(", ",nomes);
  }
}

package br.com.estoque.adapter.in.web;
import org.springframework.stereotype.Component; import java.math.BigDecimal; import java.text.DecimalFormat; import java.text.DecimalFormatSymbols; import java.util.Locale;
/** Usado nos templates como ${@fmt.qty(x)}: 1.234,5 sem zeros à direita. */
@Component("fmt") public class Formats {
  public String qty(BigDecimal value){return value==null?"—":new DecimalFormat("#,##0.##",DecimalFormatSymbols.getInstance(Locale.forLanguageTag("pt-BR"))).format(value);}
}

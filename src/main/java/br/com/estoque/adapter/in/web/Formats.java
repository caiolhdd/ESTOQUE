package br.com.estoque.adapter.in.web;
import org.springframework.stereotype.Component; import java.math.BigDecimal; import java.text.DecimalFormat; import java.text.DecimalFormatSymbols; import java.util.Locale;
/** Usado nos templates como ${@fmt.qty(x)} (1.234,5) e ${@fmt.money(x)} (R$ 1.234,50). */
@Component("fmt") public class Formats {
  private static final DecimalFormatSymbols PT_BR=DecimalFormatSymbols.getInstance(Locale.forLanguageTag("pt-BR"));
  public String qty(BigDecimal value){return value==null?"—":new DecimalFormat("#,##0.###",PT_BR).format(value);}
  public String money(BigDecimal value){return value==null?"—":"R$ "+new DecimalFormat("#,##0.00",PT_BR).format(value);}
}

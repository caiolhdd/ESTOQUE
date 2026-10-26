package br.com.estoque.adapter.in.web;
import br.com.estoque.domain.inventory.MovementReason;
import org.springframework.stereotype.Component; import java.math.BigDecimal; import java.text.DecimalFormat; import java.text.DecimalFormatSymbols; import java.util.Locale;
/** Usado nos templates como ${@fmt.qty(x)} (1.234,5), ${@fmt.money(x)} (R$ 1.234,50) e ${@fmt.reason(m)} (nome legível do motivo). */
@Component("fmt") public class Formats {
  private static final DecimalFormatSymbols PT_BR=DecimalFormatSymbols.getInstance(Locale.forLanguageTag("pt-BR"));
  public String qty(BigDecimal value){return value==null?"—":new DecimalFormat("#,##0.###",PT_BR).format(value);}
  public String money(BigDecimal value){return value==null?"—":"R$ "+new DecimalFormat("#,##0.00",PT_BR).format(value);}
  public String kind(br.com.estoque.domain.catalog.ItemKind k){return k==null?"—":switch(k){case PECA->"Peça";case FERRAMENTA->"Ferramenta";case EQUIPAMENTO->"Equipamento";};}
  public String reason(MovementReason r){
    if(r==null)return "—";
    return switch(r){
      case COMPRA->"Compra"; case VENDA->"Venda"; case DEVOLUCAO->"Devolução de cliente"; case DEVOLUCAO_FORNECEDOR->"Devolução ao fornecedor";
      case PERDA->"Perda / avaria"; case TRANSFERENCIA->"Transferência"; case AJUSTE_MANUAL->"Ajuste de inventário";
      case RETIRADA_FUNCIONARIO->"Retirada por técnico"; case DEVOLUCAO_FUNCIONARIO->"Devolução de técnico"; case AJUSTE_DEVOLUCAO->"Desfazimento de devolução anterior"; case REPOSICAO_FORNECEDOR->"Reposição do fornecedor"; case LEGADO->"Registro antigo";
    };
  }
}

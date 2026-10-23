package br.com.estoque.application.port.in;
import br.com.estoque.domain.purchasing.SupplierClaim; import java.math.BigDecimal; import java.util.List;
/** Pendências com fornecedor que não nasceram de um recebimento, e o encerramento sem reposição. */
public interface SupplierClaimUseCase {
  /** Item do estoque que deu defeito volta ao fornecedor: sai do saldo e abre pendência de GARANTIA. */
  SupplierClaim sendToWarranty(Long supplierId,Long productId,BigDecimal quantity,String sentBy,String note);
  SupplierClaim settleWithCredit(Long claimId,String note);
  SupplierClaim cancel(Long claimId,String note);
  List<SupplierClaim> all();
}

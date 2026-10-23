package br.com.estoque.application.port.in;
import br.com.estoque.domain.purchasing.*; import java.math.BigDecimal; import java.util.List; import java.util.Optional;
/** Recebimento de NF-e: importar o XML, conferir linha a linha e confirmar a entrada no estoque. */
public interface ReceivingUseCase {
  GoodsReceipt importInvoice(byte[] xml);
  GoodsReceipt map(Long receiptId,int line,Long productId,BigDecimal factor);
  GoodsReceipt registerIssue(Long receiptId,int line,GoodsReceipt.Issue issue);
  GoodsReceipt clearIssues(Long receiptId,int line);
  /** claimId nulo desfaz a marcação. */
  GoodsReceipt fulfills(Long receiptId,int line,Long claimId);
  GoodsReceipt confirm(Long receiptId,String receivedBy);
  Optional<GoodsReceipt> find(Long id);
  List<GoodsReceipt> all();
  List<Supplier> suppliers();
  byte[] invoiceXml(Long receiptId);
}

package br.com.estoque.application.port.out;
import br.com.estoque.domain.purchasing.GoodsReceipt; import java.util.List; import java.util.Optional;
public interface GoodsReceiptRepositoryPort { GoodsReceipt save(GoodsReceipt receipt); Optional<GoodsReceipt> findById(Long id); List<GoodsReceipt> findAll(); boolean existsByAccessKey(String accessKey); }

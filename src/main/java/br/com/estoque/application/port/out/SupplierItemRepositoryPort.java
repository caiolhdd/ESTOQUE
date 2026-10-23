package br.com.estoque.application.port.out;
import br.com.estoque.domain.purchasing.SupplierItem; import java.util.List; import java.util.Map;
/** Vínculos código do fornecedor → item. saveAll atualiza o vínculo existente do mesmo fornecedor + código. */
public interface SupplierItemRepositoryPort { Map<String,SupplierItem> findBySupplier(Long supplierId); void saveAll(List<SupplierItem> links); }

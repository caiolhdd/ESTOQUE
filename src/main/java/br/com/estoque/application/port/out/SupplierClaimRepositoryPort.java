package br.com.estoque.application.port.out;
import br.com.estoque.domain.purchasing.SupplierClaim; import java.util.List; import java.util.Optional;
public interface SupplierClaimRepositoryPort { SupplierClaim save(SupplierClaim claim); Optional<SupplierClaim> findById(Long id); List<SupplierClaim> findAll(); }

package br.com.estoque.application.port.out;
import br.com.estoque.domain.purchasing.*; import java.util.List; import java.util.Optional;
public interface SupplierRepositoryPort { Supplier save(Supplier supplier); Optional<Supplier> findById(Long id); Optional<Supplier> findByCnpj(Cnpj cnpj); List<Supplier> findAll(); }

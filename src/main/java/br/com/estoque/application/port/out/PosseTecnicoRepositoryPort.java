package br.com.estoque.application.port.out;
import br.com.estoque.domain.fieldservice.PosseTecnico;
import java.util.List; import java.util.Optional;
public interface PosseTecnicoRepositoryPort { PosseTecnico save(PosseTecnico posse); Optional<PosseTecnico> findById(Long id); List<PosseTecnico> findAll(); }

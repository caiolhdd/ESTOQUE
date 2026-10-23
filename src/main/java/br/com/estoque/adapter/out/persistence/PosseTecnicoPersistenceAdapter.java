package br.com.estoque.adapter.out.persistence;
import br.com.estoque.application.port.out.PosseTecnicoRepositoryPort; import br.com.estoque.domain.fieldservice.PosseTecnico; import org.springframework.stereotype.Repository; import java.util.List; import java.util.Optional;
@Repository class PosseTecnicoPersistenceAdapter implements PosseTecnicoRepositoryPort {
  private final SpringDataPosseTecnicoRepository repository; PosseTecnicoPersistenceAdapter(SpringDataPosseTecnicoRepository repository){this.repository=repository;}
  public PosseTecnico save(PosseTecnico p){var e=new PosseTecnicoJpaEntity(p.id(),p.tecnicoId(),p.dataSaida(),p.horaSaida(),p.observacao(),p.itens().stream().map(i->new PosseTecnicoJpaEntity.Item(i.productId(),i.quantidade(),i.devolvida(),i.usada(),i.atendimentos().stream().map(a->new PosseTecnicoJpaEntity.Atendimento(a.atendimentoId(),a.quantidade())).toList())).toList());return toDomain(repository.save(e));}
  public Optional<PosseTecnico> findById(Long id){return repository.findById(id).map(PosseTecnicoPersistenceAdapter::toDomain);} public List<PosseTecnico> findAll(){return repository.findAll().stream().map(PosseTecnicoPersistenceAdapter::toDomain).toList();}
  private static PosseTecnico toDomain(PosseTecnicoJpaEntity e){return PosseTecnico.restaurar(e.id,e.tecnicoId,e.dataSaida,e.horaSaida,e.observacao,e.itens.stream().map(i->new PosseTecnico.Item(i.productId,i.quantidade,i.devolvida,i.usada,i.atendimentos.stream().map(a->new PosseTecnico.Atendimento(a.atendimentoId,a.quantidade)).toList())).toList());}
}

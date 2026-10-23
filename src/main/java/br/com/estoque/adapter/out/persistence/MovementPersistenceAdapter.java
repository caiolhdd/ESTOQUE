package br.com.estoque.adapter.out.persistence;
import br.com.estoque.application.port.out.StockMovementRepositoryPort; import br.com.estoque.domain.inventory.*; import org.springframework.stereotype.Repository; import java.util.List;
@Repository class MovementPersistenceAdapter implements StockMovementRepositoryPort {
  private final SpringDataMovementRepository movements; private final SpringDataProductRepository products;
  MovementPersistenceAdapter(SpringDataMovementRepository movements,SpringDataProductRepository products){this.movements=movements;this.products=products;}
  @Override public StockMovement append(StockMovement m){ProductJpaEntity product=products.getReferenceById(m.productId());return toDomain(movements.save(new MovementJpaEntity(m.id(),product,m.type(),m.reason(),m.quantity(),m.responsible(),m.employee(),m.originDestination(),m.document(),m.note(),m.occurredAt(),m.condition())));}
  @Override public List<StockMovement> findRecent(int limit){return movements.findTop20ByOrderByOccurredAtDesc().stream().limit(limit).map(MovementPersistenceAdapter::toDomain).toList();}
  @Override public List<StockMovement> findAll(){return movements.findAllByOrderByOccurredAtDesc().stream().map(MovementPersistenceAdapter::toDomain).toList();}
  @Override public long countByType(MovementType type){return movements.countByType(type);}
  private static StockMovement toDomain(MovementJpaEntity e){return StockMovement.restore(e.id(),e.product().id(),e.type(),e.reason()==null?MovementReason.LEGADO:e.reason(),e.quantity(),e.responsible(),e.employee(),e.originDestination(),e.document(),e.note(),e.occurredAt(),e.condition());}
}

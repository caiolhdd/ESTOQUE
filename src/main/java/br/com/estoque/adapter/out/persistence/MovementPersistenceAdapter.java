package br.com.estoque.adapter.out.persistence;
import br.com.estoque.application.port.out.StockMovementRepositoryPort; import br.com.estoque.domain.inventory.*; import org.springframework.stereotype.Repository; import java.util.List;
@Repository class MovementPersistenceAdapter implements StockMovementRepositoryPort {
  private final SpringDataMovementRepository movements; private final SpringDataProductRepository products; private final SpringDataModeloProdutoRepository modelos;
  MovementPersistenceAdapter(SpringDataMovementRepository movements,SpringDataProductRepository products,SpringDataModeloProdutoRepository modelos){this.movements=movements;this.products=products;this.modelos=modelos;}
  @Override public StockMovement append(StockMovement m){ProductJpaEntity product=products.getReferenceById(m.productId());ModeloProdutoJpaEntity modelo=m.modeloId()==null?null:modelos.getReferenceById(m.modeloId());return toDomain(movements.save(new MovementJpaEntity(m.id(),product,modelo,m.type(),m.reason(),m.quantity(),m.responsible(),m.employee(),m.originDestination(),m.document(),m.note(),m.occurredAt(),m.condition())));}
  @Override public List<StockMovement> findRecent(int limit){return movements.findTop20ByOrderByOccurredAtDesc().stream().limit(limit).map(MovementPersistenceAdapter::toDomain).toList();}
  @Override public List<StockMovement> findRecent(int limit,int offset){return movements.findByOrderByOccurredAtDesc(org.springframework.data.domain.PageRequest.of(offset/limit,limit)).stream().map(MovementPersistenceAdapter::toDomain).toList();}
  @Override public List<StockMovement> findAll(){return movements.findAllByOrderByOccurredAtDesc().stream().map(MovementPersistenceAdapter::toDomain).toList();}
  @Override public long countByType(MovementType type){return movements.countByType(type);}
  private static StockMovement toDomain(MovementJpaEntity e){return StockMovement.restore(e.id(),e.product().id(),e.modelo()==null?null:e.modelo().getId(),e.type(),e.reason()==null?MovementReason.LEGADO:e.reason(),e.quantity(),e.responsible(),e.employee(),e.originDestination(),e.document(),e.note(),e.occurredAt(),e.condition());}
}

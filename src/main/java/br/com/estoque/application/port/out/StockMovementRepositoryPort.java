package br.com.estoque.application.port.out;
import br.com.estoque.domain.inventory.*;
import java.util.List;
public interface StockMovementRepositoryPort { StockMovement append(StockMovement movement); List<StockMovement> findRecent(int limit); List<StockMovement> findAll(); long countByType(MovementType type); }

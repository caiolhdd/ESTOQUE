package br.com.estoque.adapter.out.persistence;
import br.com.estoque.adapter.out.persistence.PurchasingJpaEntities.PhotoRow; import br.com.estoque.domain.media.Photo; import org.springframework.data.jpa.repository.JpaRepository; import java.util.List;
public interface SpringDataPhotoRepository extends JpaRepository<PhotoRow,Long> { List<PhotoRow> findByOwnerTypeAndOwnerIdOrderByUploadedAtAsc(Photo.OwnerType type,Long ownerId); List<PhotoRow> findByOwnerTypeAndPrimaryTrue(Photo.OwnerType type); }

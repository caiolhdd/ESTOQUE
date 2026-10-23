package br.com.estoque.application.port.out;
import br.com.estoque.domain.media.Photo; import java.util.List; import java.util.Map; import java.util.Optional;
public interface PhotoRepositoryPort { Photo save(Photo photo); Optional<Photo> findById(Long id); List<Photo> findByOwner(Photo.Owner owner); Map<Long,Long> primaryPhotoIds(Photo.OwnerType type); void delete(Long id); }

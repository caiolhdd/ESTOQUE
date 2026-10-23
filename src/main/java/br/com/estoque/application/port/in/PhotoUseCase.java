package br.com.estoque.application.port.in;
import br.com.estoque.domain.media.Photo; import java.util.List; import java.util.Map;
public interface PhotoUseCase {
  record Content(Photo photo,byte[] bytes){}
  Photo upload(Photo.Owner owner,byte[] content,String caption,String uploadedBy);
  Photo replace(Long photoId,byte[] content,String uploadedBy);
  Photo makePrimary(Long photoId);
  /** Devolve o dono, para a tela saber para onde voltar. */
  Photo.Owner delete(Long photoId);
  List<Photo> of(Photo.Owner owner);
  /** id do dono → id da foto principal. */
  Map<Long,Long> primaryIds(Photo.OwnerType type);
  Content load(Long photoId);
}

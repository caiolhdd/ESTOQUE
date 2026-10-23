package br.com.estoque.adapter.in.web;

import br.com.estoque.application.port.in.PhotoUseCase;
import br.com.estoque.domain.media.Photo;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.concurrent.TimeUnit;

import static br.com.estoque.adapter.in.web.WebActions.*;

@Controller
public class FotoController {
  private final PhotoUseCase photos;
  public FotoController(PhotoUseCase photos){this.photos=photos;}

  @PostMapping("/fotos") public String upload(@RequestParam Photo.OwnerType donoTipo,@RequestParam Long donoId,@RequestParam(required=false) MultipartFile arquivo,
                                              @RequestParam(required=false) String legenda,@RequestParam(required=false) String enviadoPor,@RequestParam(required=false) String voltar,RedirectAttributes flash){
    return run(flash,localPath(voltar,"/"),"Foto enviada.",()->photos.upload(new Photo.Owner(donoTipo,donoId),bytes(arquivo),legenda,enviadoPor));
  }
  @PostMapping("/fotos/{id}/principal") public String primary(@PathVariable Long id,@RequestParam(required=false) String voltar,RedirectAttributes flash){
    return run(flash,localPath(voltar,"/"),"Foto principal alterada.",()->photos.makePrimary(id));
  }
  @PostMapping("/fotos/{id}/excluir") public String delete(@PathVariable Long id,@RequestParam(required=false) String voltar,RedirectAttributes flash){
    return run(flash,localPath(voltar,"/"),"Foto excluída.",()->photos.delete(id));
  }
  /** O tipo vem do que foi conferido no upload, não do arquivo; nosniff impede o navegador de "adivinhar" outro. */
  @GetMapping("/fotos/{id}") public ResponseEntity<byte[]> show(@PathVariable Long id){
    try{
      var c=photos.load(id);
      return ResponseEntity.ok().contentType(MediaType.parseMediaType(c.photo().type().contentType))
        .cacheControl(CacheControl.maxAge(30,TimeUnit.DAYS).cachePrivate()).header("X-Content-Type-Options","nosniff").body(c.bytes());
    }catch(IllegalArgumentException e){return ResponseEntity.notFound().build();}
  }
}

package br.com.estoque.application.service;

import br.com.estoque.application.port.in.PhotoUseCase;
import br.com.estoque.application.port.out.*;
import br.com.estoque.domain.media.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

/** Fotos: o formato é conferido pelo conteúdo; o arquivo vai para o armazenamento e só os metadados para o banco. */
public final class PhotoService implements PhotoUseCase {
  private final PhotoRepositoryPort photos; private final FileStoragePort files; private final ProductRepositoryPort products; private final GoodsReceiptRepositoryPort receipts; private final ServiceCallRepositoryPort calls; private final TransactionBoundary transactions;
  public PhotoService(PhotoRepositoryPort photos,FileStoragePort files,ProductRepositoryPort products,GoodsReceiptRepositoryPort receipts,ServiceCallRepositoryPort calls,TransactionBoundary transactions){
    this.photos=photos;this.files=files;this.products=products;this.receipts=receipts;this.calls=calls;this.transactions=transactions;
  }

  @Override public Photo upload(Photo.Owner owner,byte[] content,String caption,String uploadedBy){
    if(content==null||content.length==0)throw new IllegalArgumentException("Selecione uma foto.");
    if(content.length>Photo.MAX_BYTES)throw new IllegalArgumentException("A foto deve ter até 30 MB.");
    ImageType type=ImageType.detect(content).orElseThrow(()->new IllegalArgumentException("Formato de imagem não aceito. Use JPEG, PNG ou WebP."));
    if(uploadedBy==null||uploadedBy.isBlank())throw new IllegalArgumentException("Informe quem enviou a foto.");
    requireOwner(owner);
    String key=files.save("fotos",type.extension,content);
    try{
      return transactions.required(()->photos.save(Photo.upload(owner,key,type,content.length,sha256(content),blankToNull(caption),uploadedBy).asPrimary(photos.findByOwner(owner).isEmpty())));
    }catch(RuntimeException e){files.delete(key);throw e;}
  }
  @Override public Photo makePrimary(Long id){return transactions.required(()->{
    Photo chosen=photo(id);
    photos.findByOwner(chosen.owner()).stream().filter(p->p.primary()&&!p.id().equals(id)).forEach(p->photos.save(p.asPrimary(false)));
    return photos.save(chosen.asPrimary(true));
  });}
  @Override public Photo replace(Long id,byte[] content,String uploadedBy){
    if(content==null||content.length==0)throw new IllegalArgumentException("Selecione uma foto.");
    if(content.length>Photo.MAX_BYTES)throw new IllegalArgumentException("A foto deve ter até 30 MB.");
    ImageType type=ImageType.detect(content).orElseThrow(()->new IllegalArgumentException("Formato de imagem não aceito."));
    Photo old=photo(id); String key=files.save("fotos",type.extension,content);
    try{return transactions.required(()->photos.save(new Photo(old.id(),old.owner(),key,type,content.length,sha256(content),old.caption(),old.uploadedAt(),uploadedBy,old.primary())));}
    catch(RuntimeException e){files.delete(key);throw e;} finally {if(!key.equals(old.storageKey()))files.delete(old.storageKey());}
  }
  @Override public Photo.Owner delete(Long id){
    Photo gone=transactions.required(()->{
      Photo p=photo(id); photos.delete(id);
      if(p.primary())photos.findByOwner(p.owner()).stream().findFirst().ifPresent(next->photos.save(next.asPrimary(true)));
      return p;
    });
    files.delete(gone.storageKey());
    return gone.owner();
  }
  @Override public List<Photo> of(Photo.Owner owner){return photos.findByOwner(owner);}
  @Override public Map<Long,Long> primaryIds(Photo.OwnerType type){return photos.primaryPhotoIds(type);}
  @Override public Content load(Long id){Photo p=photo(id);return new Content(p,files.read(p.storageKey()));}

  private void requireOwner(Photo.Owner o){
    if(o==null)throw new IllegalArgumentException("Foto sem dono.");
    boolean exists=switch(o.type()){
      case ITEM->products.findById(o.id()).isPresent();
      case RECEBIMENTO->receipts.findById(o.id()).isPresent();
      case RETIRADA->calls.findById(o.id()/1_000_000L).isPresent();
      case DEVOLUCAO->calls.findById(o.id()>1_000_000L?o.id()/1_000_000L:o.id()).isPresent();
    };
    if(!exists)throw new IllegalArgumentException("O registro da foto não existe.");
  }
  private Photo photo(Long id){return photos.findById(id).orElseThrow(()->new IllegalArgumentException("Foto "+id+" não encontrada."));}
  private static String blankToNull(String s){return s==null||s.isBlank()?null:s.trim();}
  private static String sha256(byte[] content){
    try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));}
    catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
  }
}

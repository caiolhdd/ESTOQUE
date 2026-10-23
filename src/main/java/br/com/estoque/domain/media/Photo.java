package br.com.estoque.domain.media;

import java.time.LocalDateTime;

/**
 * Metadados de uma foto; o arquivo fica no armazenamento (pasta do servidor) sob storageKey.
 * O dono é o que a foto documenta: um item, um recebimento ou as devoluções de um atendimento (id do atendimento).
 */
public record Photo(Long id,Owner owner,String storageKey,ImageType type,long sizeBytes,String sha256,String caption,LocalDateTime uploadedAt,String uploadedBy,boolean primary){
  public enum OwnerType { ITEM, RECEBIMENTO, RETIRADA, DEVOLUCAO }
  public record Owner(OwnerType type,Long id){
    public Owner{if(type==null||id==null)throw new IllegalArgumentException("Foto sem dono.");}
  }
  public static final long MAX_BYTES=10L*1024*1024;

  public Photo{
    if(owner==null)throw new IllegalArgumentException("Foto sem dono.");
    if(storageKey==null||storageKey.isBlank())throw new IllegalArgumentException("Foto sem arquivo.");
    if(type==null)throw new IllegalArgumentException("Formato de imagem não aceito. Use JPEG, PNG ou WebP.");
    if(sizeBytes<=0||sizeBytes>MAX_BYTES)throw new IllegalArgumentException("A foto deve ter até 10 MB.");
    if(uploadedBy==null||uploadedBy.isBlank())throw new IllegalArgumentException("Informe quem enviou a foto.");
  }
  public static Photo upload(Owner owner,String storageKey,ImageType type,long sizeBytes,String sha256,String caption,String uploadedBy){
    return new Photo(null,owner,storageKey,type,sizeBytes,sha256,caption,LocalDateTime.now(),uploadedBy.trim(),false);
  }
  public Photo asPrimary(boolean primary){return new Photo(id,owner,storageKey,type,sizeBytes,sha256,caption,uploadedAt,uploadedBy,primary);}
}

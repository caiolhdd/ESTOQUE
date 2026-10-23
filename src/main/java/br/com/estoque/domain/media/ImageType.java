package br.com.estoque.domain.media;

import java.util.Optional;

/** Formatos aceitos, reconhecidos pelos primeiros bytes do arquivo (nunca pela extensão ou pelo que o navegador diz). */
public enum ImageType {
  JPEG("image/jpeg","jpg"), PNG("image/png","png"), WEBP("image/webp","webp");

  public final String contentType, extension;
  ImageType(String contentType,String extension){this.contentType=contentType;this.extension=extension;}

  public static Optional<ImageType> detect(byte[] h){
    if(h==null)return Optional.empty();
    if(h.length>=3&&(h[0]&0xFF)==0xFF&&(h[1]&0xFF)==0xD8&&(h[2]&0xFF)==0xFF)return Optional.of(JPEG);
    if(h.length>=8&&(h[0]&0xFF)==0x89&&h[1]=='P'&&h[2]=='N'&&h[3]=='G'&&h[4]==0x0D&&h[5]==0x0A&&h[6]==0x1A&&h[7]==0x0A)return Optional.of(PNG);
    if(h.length>=12&&h[0]=='R'&&h[1]=='I'&&h[2]=='F'&&h[3]=='F'&&h[8]=='W'&&h[9]=='E'&&h[10]=='B'&&h[11]=='P')return Optional.of(WEBP);
    return Optional.empty();
  }
}

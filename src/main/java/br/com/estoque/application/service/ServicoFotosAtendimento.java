package br.com.estoque.application.service;

import br.com.estoque.application.port.in.PhotoUseCase;
import br.com.estoque.domain.fieldservice.ReferenciaFotoItemAtendimento;
import br.com.estoque.domain.media.Photo;

/** Coordena fotos associadas a itens retirados em atendimentos. */
public final class ServicoFotosAtendimento {
  private final PhotoUseCase fotos;
  public ServicoFotosAtendimento(PhotoUseCase fotos){this.fotos=fotos;}
  public Photo enviarFotoDeSaida(Long atendimentoId,Long produtoId,byte[] conteudo,String responsavel){
    var referencia=new ReferenciaFotoItemAtendimento(atendimentoId,produtoId);
    return fotos.upload(new Photo.Owner(Photo.OwnerType.RETIRADA,referencia.idDonoArmazenamento()),conteudo,"Saída do item "+produtoId,responsavel);
  }
}

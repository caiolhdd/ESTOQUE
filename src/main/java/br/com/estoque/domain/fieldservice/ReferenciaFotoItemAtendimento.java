package br.com.estoque.domain.fieldservice;

/** Identifica fotos pertencentes a um item específico dentro de um atendimento. */
public record ReferenciaFotoItemAtendimento(Long atendimentoId, Long produtoId) {
  public Long idDonoArmazenamento(){ return atendimentoId * 1_000_000L + produtoId; }
  public static ReferenciaFotoItemAtendimento aPartirDoId(Long idDonoArmazenamento){
    return new ReferenciaFotoItemAtendimento(idDonoArmazenamento / 1_000_000L, idDonoArmazenamento % 1_000_000L);
  }
}

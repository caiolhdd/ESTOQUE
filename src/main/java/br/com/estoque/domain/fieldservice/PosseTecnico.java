package br.com.estoque.domain.fieldservice;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Saída logística para um técnico, que pode atender vários chamados antes de devolver os itens. */
public final class PosseTecnico {
  public record Item(Long productId, BigDecimal quantidade, BigDecimal devolvida, BigDecimal usada, List<Atendimento> atendimentos) {
    public Item { atendimentos=List.copyOf(atendimentos==null?List.of():atendimentos); }
    public BigDecimal emPosse(){return quantidade.subtract(devolvida).subtract(usada);}
    public Item devolver(BigDecimal valor){BigDecimal nova=devolvida.add(positive(valor));if(nova.compareTo(quantidade.subtract(usada))>0)throw new IllegalArgumentException("A devolução não pode superar o saldo da posse.");return new Item(productId,quantidade,nova,usada,atendimentos);}
    public Item usar(BigDecimal valor){BigDecimal nova=usada.add(positive(valor));if(nova.compareTo(quantidade.subtract(devolvida))>0)throw new IllegalArgumentException("O uso não pode superar o saldo da posse.");return new Item(productId,quantidade,devolvida,nova,atendimentos);}
    public Item relacionar(Long atendimentoId,BigDecimal valor){if(positive(valor).compareTo(emPosse())>0)throw new IllegalArgumentException("A quantidade relacionada não pode superar o que está com o técnico.");List<Atendimento> nova=new ArrayList<>(atendimentos);nova.add(new Atendimento(atendimentoId,positive(valor)));return new Item(productId,quantidade,devolvida,usada,nova);}
  }
  public record Atendimento(Long atendimentoId,BigDecimal quantidade){}
  private final Long id, tecnicoId; private final LocalDate dataSaida; private final LocalTime horaSaida; private final String observacao; private final List<Item> itens;
  private PosseTecnico(Long id,Long tecnicoId,LocalDate dataSaida,LocalTime horaSaida,String observacao,List<Item> itens){if(tecnicoId==null)throw new IllegalArgumentException("Selecione o técnico.");if(dataSaida==null||horaSaida==null)throw new IllegalArgumentException("Informe data e hora da saída.");if(itens==null||itens.isEmpty())throw new IllegalArgumentException("Inclua pelo menos um item na posse.");this.id=id;this.tecnicoId=tecnicoId;this.dataSaida=dataSaida;this.horaSaida=horaSaida;this.observacao=observacao;this.itens=List.copyOf(itens);}
  public static PosseTecnico criar(Long tecnicoId,LocalDate data,LocalTime hora,String observacao,List<Item> itens){return new PosseTecnico(null,tecnicoId,data,hora,observacao,itens);}
  public static PosseTecnico restaurar(Long id,Long tecnicoId,LocalDate data,LocalTime hora,String observacao,List<Item> itens){return new PosseTecnico(id,tecnicoId,data,hora,observacao,itens);}
  public PosseTecnico devolver(Long productId,BigDecimal quantidade){return alterar(item(productId).devolver(quantidade));}
  public PosseTecnico usar(Long productId,BigDecimal quantidade){return alterar(item(productId).usar(quantidade));}
  public PosseTecnico relacionar(Long productId,Long atendimentoId,BigDecimal quantidade){return alterar(item(productId).relacionar(atendimentoId,quantidade));}
  private PosseTecnico alterar(Item alterado){List<Item> nova=new ArrayList<>(itens.stream().filter(i->!i.productId().equals(alterado.productId())).toList());nova.add(alterado);return new PosseTecnico(id,tecnicoId,dataSaida,horaSaida,observacao,nova);}
  private Item item(Long productId){return itens.stream().filter(i->i.productId().equals(productId)).findFirst().orElseThrow(()->new IllegalArgumentException("Item não está nesta posse."));}
  private static BigDecimal positive(BigDecimal v){if(v==null||v.signum()<=0)throw new IllegalArgumentException("A quantidade deve ser maior que zero.");return v;}
  public Long id(){return id;} public Long tecnicoId(){return tecnicoId;} public LocalDate dataSaida(){return dataSaida;} public LocalTime horaSaida(){return horaSaida;} public String observacao(){return observacao;} public List<Item> itens(){return itens;}
}

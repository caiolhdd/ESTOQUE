package br.com.estoque.domain.fieldservice;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class PosseTecnicoTest {
  private PosseTecnico entrega(){return PosseTecnico.criar(1L,LocalDate.now(),LocalTime.NOON,null,List.of(new PosseTecnico.Item(5L,new BigDecimal("3"),BigDecimal.ZERO,BigDecimal.ZERO,List.of())));}

  @Test void relacionarNaoPassaDoQueEstaComOTecnico(){
    assertThrows(IllegalArgumentException.class,()->entrega().relacionar(5L,9L,new BigDecimal("4")));
  }

  @Test void pecaRelacionadaEUsadaSaiDoSaldo(){
    var item=entrega().relacionar(5L,9L,new BigDecimal("2")).usar(5L,new BigDecimal("2")).itens().get(0);
    assertEquals(0,item.emPosse().compareTo(BigDecimal.ONE));
    assertEquals(1,item.atendimentos().size());
  }
}

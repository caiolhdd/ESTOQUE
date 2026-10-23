package br.com.estoque.domain.fieldservice;

import br.com.estoque.domain.catalog.ItemKind;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class ServiceCallTest {
  private static final BigDecimal ONE=BigDecimal.ONE, TWO=new BigDecimal("2");

  @Test void tracksWithdrawnReturnedAndUsed(){
    ServiceCall call=ServiceCall.open(1L,2L,"manutenção").withdraw(10L,TWO).withdraw(20L,ONE).use(10L,ItemKind.PECA,ONE).giveBack(10L,ONE).giveBack(20L,ONE);
    var part=call.items().stream().filter(i->i.productId()==10L).findFirst().orElseThrow();
    assertEquals(0,TWO.compareTo(part.withdrawn())); assertEquals(0,ONE.compareTo(part.used())); assertEquals(0,part.pending().signum());
    assertFalse(call.close().isOpen());
  }
  @Test void teamKeepsOrderWithoutDuplicatesAndNeedsSomeone(){
    ServiceCall call=ServiceCall.open(java.util.List.of(5L,7L,5L),2L,null);
    assertEquals(java.util.List.of(5L,7L),call.employeeIds());
    assertEquals(5L,call.employeeId());
    assertTrue(call.hasEmployee(7L));
    assertThrows(IllegalArgumentException.class,()->ServiceCall.open(java.util.List.of(),2L,null));
  }
  @Test void cannotCloseWhileEmployeeHoldsItems(){
    assertThrows(IllegalArgumentException.class,()->ServiceCall.open(1L,2L,null).withdraw(10L,ONE).close());
  }
  @Test void toolsAreNeverConsumed(){
    assertThrows(IllegalArgumentException.class,()->ServiceCall.open(1L,2L,null).withdraw(10L,ONE).use(10L,ItemKind.FERRAMENTA,ONE));
  }
  @Test void cannotReturnMoreThanHeld(){
    assertThrows(IllegalArgumentException.class,()->ServiceCall.open(1L,2L,null).withdraw(10L,ONE).giveBack(10L,TWO));
  }
}

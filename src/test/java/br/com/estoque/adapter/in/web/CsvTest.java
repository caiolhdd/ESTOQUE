package br.com.estoque.adapter.in.web;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class CsvTest {
  @Test void numerosComVirgulaETextoProtegido(){
    assertEquals("12,5;\"a;b\";\"diz \"\"oi\"\"\";'=SOMA(A1);;3\r\n",
      Csv.linha(Arrays.asList(new BigDecimal("12.50"),"a;b","diz \"oi\"","=SOMA(A1)",null,3)));
  }
  @Test void numeroNegativoContinuaNumero(){
    assertEquals("-2\r\n",Csv.linha(Arrays.asList(new BigDecimal("-2.000"))));
  }
}

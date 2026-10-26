package br.com.estoque.adapter.in.web;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ApelidosNasTelasTest {
  @Test void tiraVaziosERepetidosSemDiferenciarMaiusculas(){
    assertEquals("fio PP, cabinho",ApelidosNasTelas.normalizar(" fio PP ,, cabinho; FIO pp\n"));
  }
  @Test void semNomesFicaNulo(){
    assertNull(ApelidosNasTelas.normalizar(" , ; "));
    assertNull(ApelidosNasTelas.normalizar(null));
  }
}

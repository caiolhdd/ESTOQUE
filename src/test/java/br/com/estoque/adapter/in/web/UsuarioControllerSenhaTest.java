package br.com.estoque.adapter.in.web;
import org.junit.jupiter.api.Test; import static org.junit.jupiter.api.Assertions.*;
class UsuarioControllerSenhaTest {
  @Test void senhaNovaEhBcryptEConfere(){String h=UsuarioController.hash("segredo");assertTrue(h.startsWith("$2"));assertTrue(UsuarioController.confere("segredo",h));assertFalse(UsuarioController.confere("errada",h));}
  @Test void senhaAntigaSha256AindaConfere(){String admin="8c6976e5b5410415bde908bd4dee15dfb167a9c873fc4bb8a81f6f2ab448a918";assertTrue(UsuarioController.confere("admin",admin));assertFalse(UsuarioController.confere("Admin",admin));}
}

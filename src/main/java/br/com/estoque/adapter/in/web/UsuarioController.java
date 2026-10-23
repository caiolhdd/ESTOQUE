package br.com.estoque.adapter.in.web;
import br.com.estoque.adapter.out.persistence.*; import org.springframework.stereotype.Controller; import org.springframework.ui.Model; import org.springframework.web.bind.annotation.*; import org.springframework.web.servlet.mvc.support.RedirectAttributes;
@Controller public class UsuarioController {
  private final SpringDataUsuarioRepository usuarios;
  public UsuarioController(SpringDataUsuarioRepository usuarios){this.usuarios=usuarios;}
  @GetMapping("/login") public String login(){return "login";}
  @PostMapping("/login") public String autenticar(@RequestParam String login,@RequestParam String senha,jakarta.servlet.http.HttpSession sessao,RedirectAttributes flash){var u=usuarios.findByLoginAndAtivoTrue(login).orElse(null);if(u==null||!hash(senha).equals(u.getSenhaHash())){flash.addFlashAttribute("erro","Login ou senha inválidos.");return "redirect:/login";}sessao.setAttribute("usuario",u.getLogin());sessao.setAttribute("usuarioId",u.getId());sessao.setAttribute("administrador",u.isAdministrador());return "redirect:/";}
  @PostMapping("/logout") public String sair(jakarta.servlet.http.HttpSession sessao){sessao.invalidate();return "redirect:/login";}
  @GetMapping("/usuarios") public String listar(Model model){model.addAttribute("pagina","usuarios");model.addAttribute("usuarios",usuarios.findAll());return "usuarios";}
  @PostMapping("/usuarios") public String criar(@RequestParam String nome,@RequestParam String login,@RequestParam String senha,@RequestParam(defaultValue="false") boolean administrador,RedirectAttributes flash){usuarios.save(new UsuarioJpaEntity(nome,login,hash(senha),administrador));flash.addFlashAttribute("sucesso","Usuário cadastrado.");return "redirect:/usuarios";}
  static String hash(String valor){try{return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(valor.getBytes(java.nio.charset.StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
}

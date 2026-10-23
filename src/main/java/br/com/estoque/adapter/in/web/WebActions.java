package br.com.estoque.adapter.in.web;

import br.com.estoque.domain.catalog.InsufficientStockException;
import br.com.estoque.domain.catalog.ProductNotFoundException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.function.Supplier;

/** Padrão POST → mensagem → redirect usado por todos os controllers. Erros de negócio viram mensagem na tela. */
final class WebActions {
  private WebActions(){}

  static String run(RedirectAttributes flash,String target,String success,Supplier<?> action){
    try{action.get();flash.addFlashAttribute("sucesso",success);}
    catch(IllegalArgumentException|InsufficientStockException|ProductNotFoundException e){flash.addFlashAttribute("erro",e.getMessage());}
    return "redirect:"+target;
  }
  /** Só caminhos internos ("/x"), nunca "//host" ou URL absoluta: evita redirecionamento aberto. */
  static String localPath(String path,String fallback){return path!=null&&path.startsWith("/")&&!path.startsWith("//")&&!path.contains("\\")?path:fallback;}
  static byte[] bytes(MultipartFile file){
    if(file==null||file.isEmpty())return null;
    try{return file.getBytes();}catch(IOException e){throw new UncheckedIOException(e);}
  }
}

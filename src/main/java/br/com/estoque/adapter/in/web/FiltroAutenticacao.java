package br.com.estoque.adapter.in.web;
import jakarta.servlet.*; import jakarta.servlet.http.*; import org.springframework.web.filter.OncePerRequestFilter; import org.springframework.stereotype.Component; import java.io.IOException;
@Component public class FiltroAutenticacao extends OncePerRequestFilter {
  @Override protected void doFilterInternal(HttpServletRequest requisicao,HttpServletResponse resposta,FilterChain cadeia)throws ServletException,IOException{
    String caminho=requisicao.getRequestURI(); boolean publico=caminho.equals("/login")||caminho.startsWith("/css/")||caminho.startsWith("/js/")||caminho.startsWith("/fotos/");
    if(!publico&&requisicao.getSession().getAttribute("usuario")==null){resposta.sendRedirect("/login");return;}
    if(caminho.startsWith("/usuarios")&&!Boolean.TRUE.equals(requisicao.getSession().getAttribute("administrador"))){resposta.sendError(HttpServletResponse.SC_FORBIDDEN,"Apenas administradores podem gerenciar usuários.");return;}
    cadeia.doFilter(requisicao,resposta);
  }
}

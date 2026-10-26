package br.com.estoque.adapter.in.web;
import jakarta.servlet.*; import jakarta.servlet.http.*; import org.springframework.cache.CacheManager; import org.springframework.stereotype.Component; import org.springframework.web.filter.OncePerRequestFilter; import java.io.IOException;
/** Depois de qualquer gravação (POST), limpa os caches do painel e do catálogo: a próxima tela já mostra o que acabou de ser salvo. */
@Component public class LimpaCacheAposGravar extends OncePerRequestFilter {
  private final CacheManager caches; public LimpaCacheAposGravar(CacheManager caches){this.caches=caches;}
  @Override protected void doFilterInternal(HttpServletRequest requisicao,HttpServletResponse resposta,FilterChain cadeia)throws ServletException,IOException{
    try{cadeia.doFilter(requisicao,resposta);}
    finally{if(!"GET".equals(requisicao.getMethod()))caches.getCacheNames().forEach(n->{var c=caches.getCache(n);if(c!=null)c.clear();});}
  }
}

package br.com.estoque.adapter.in.web;
import br.com.estoque.adapter.out.persistence.*; import br.com.estoque.application.service.*; import org.springframework.stereotype.Controller; import org.springframework.ui.Model; import org.springframework.web.bind.annotation.*; import org.springframework.web.multipart.MultipartFile; import org.springframework.http.*; import java.util.Locale; import jakarta.servlet.http.HttpSession;
@Controller public class UnidadeSerializadaController {
  private final SpringDataUnidadeSerializadaRepository unidades; private final SpringDataModeloProdutoRepository modelos; private final SpringDataFotoUnidadeSerializadaRepository fotos; private final ServicoFotosUnidadeSerializada servicoFotos; private final ServicoFotoModeloProduto servicoFotoModelo; private final br.com.estoque.application.port.out.ProductRepositoryPort produtos; private final br.com.estoque.application.port.out.ModeloProdutoRepositoryPort modelosDominio; private final ServicoAuditoria auditoria; private final SpringDataAuditoriaRepository auditorias;
  public UnidadeSerializadaController(SpringDataUnidadeSerializadaRepository unidades,SpringDataModeloProdutoRepository modelos,SpringDataFotoUnidadeSerializadaRepository fotos,ServicoFotosUnidadeSerializada servicoFotos,ServicoFotoModeloProduto servicoFotoModelo,br.com.estoque.application.port.out.ProductRepositoryPort produtos,br.com.estoque.application.port.out.ModeloProdutoRepositoryPort modelosDominio,ServicoAuditoria auditoria,SpringDataAuditoriaRepository auditorias){this.produtos=produtos;this.modelosDominio=modelosDominio;this.auditoria=auditoria;this.auditorias=auditorias;this.unidades=unidades;this.modelos=modelos;this.fotos=fotos;this.servicoFotos=servicoFotos;this.servicoFotoModelo=servicoFotoModelo;}
  @GetMapping("/estoque/{produtoId}/unidades") public String listar(@PathVariable Long produtoId){return "redirect:/estoque/"+produtoId+"#unidades";}
  @GetMapping("/estoque/{produtoId}/modelos") public String listarModelos(@PathVariable Long produtoId){return "redirect:/estoque/"+produtoId+"#modelos";}
  @PostMapping("/estoque/{produtoId}/modelos") public String cadastrarModelo(@PathVariable Long produtoId,@RequestParam String nome,@RequestParam(required=false) String descricao){modelos.save(new ModeloProdutoJpaEntity(produtoId,nome,descricao));return "redirect:/estoque/"+produtoId+"#unidades";}
  @PostMapping("/modelos/{id}/foto") public String fotoModelo(@PathVariable Long id,@RequestParam MultipartFile arquivo){try{servicoFotoModelo.enviar(id,arquivo.getBytes());return "redirect:/estoque/"+modelos.findById(id).orElseThrow().getProdutoId()+"#modelos";}catch(Exception e){return "redirect:/estoque";}}
  @GetMapping("/fotos-modelo/{id}") public ResponseEntity<byte[]> fotoModeloArquivo(@PathVariable Long id){String a=servicoFotoModelo.arquivo(id);String tipo=a.toLowerCase(Locale.ROOT).endsWith(".png")?"image/png":a.toLowerCase(Locale.ROOT).endsWith(".webp")?"image/webp":"image/jpeg";return ResponseEntity.ok().contentType(MediaType.parseMediaType(tipo)).header("X-Content-Type-Options","nosniff").body(servicoFotoModelo.ler(id));}
  @PostMapping("/estoque/{produtoId}/unidades") public String cadastrar(@PathVariable Long produtoId,@RequestParam String numeroSerie,@RequestParam(required=false) Long modeloId,HttpSession sessao,org.springframework.web.servlet.mvc.support.RedirectAttributes flash){
    return WebActions.run(flash,"/estoque/"+produtoId+"#unidades","Unidade cadastrada.",()->{String serie=serie(numeroSerie);
      if(unidades.existsByProdutoIdAndNumeroSerieIgnoreCase(produtoId,serie))throw new IllegalArgumentException("O número de série "+serie+" já está cadastrado neste item.");
      validarSaldo(produtoId,modeloId,0);
      var u=new UnidadeSerializadaJpaEntity(produtoId,serie);u.definirModelo(modeloId);u=unidades.save(u);
      auditoria.registrar((Long)sessao.getAttribute("usuarioId"),"unidade_serializada",u.getId(),"cadastro",null,serie+" · "+nomeModelo(modeloId));return u;});}
  @org.springframework.beans.factory.annotation.Autowired private org.springframework.transaction.support.TransactionTemplate tx;
  /** Vários números de série de uma vez para unidades que já estão no saldo; se um falhar, nenhum é gravado. */
  @PostMapping("/estoque/{produtoId}/unidades/varias") public String cadastrarVarias(@PathVariable Long produtoId,@RequestParam String series,@RequestParam(required=false) Long modeloId,HttpSession sessao,org.springframework.web.servlet.mvc.support.RedirectAttributes flash){
    var lista=java.util.Arrays.stream(series.split("[\r\n,;]+")).map(String::trim).filter(s->!s.isEmpty()).toList();
    return WebActions.run(flash,"/estoque/"+produtoId+"#unidades",lista.size()+" número(s) de série cadastrado(s).",()->tx.execute(st->{
      if(lista.isEmpty())throw new IllegalArgumentException("Informe pelo menos um número de série.");
      if(new java.util.HashSet<>(lista.stream().map(s->s.toUpperCase(Locale.ROOT)).toList()).size()<lista.size())throw new IllegalArgumentException("Há número de série repetido na lista.");
      for(String numero:lista){String serie=serie(numero);
        if(unidades.existsByProdutoIdAndNumeroSerieIgnoreCase(produtoId,serie))throw new IllegalArgumentException("O número de série "+serie+" já está cadastrado neste item.");
        validarSaldo(produtoId,modeloId,0);
        var u=new UnidadeSerializadaJpaEntity(produtoId,serie);u.definirModelo(modeloId);u=unidades.save(u);
        auditoria.registrar((Long)sessao.getAttribute("usuarioId"),"unidade_serializada",u.getId(),"cadastro",null,serie+" · "+nomeModelo(modeloId));}
      return null;}));}
  @PostMapping("/unidades/{id}") public String editar(@PathVariable Long id,@RequestParam String numeroSerie,@RequestParam(required=false) Long modeloId,HttpSession sessao,org.springframework.web.servlet.mvc.support.RedirectAttributes flash){
    var u=unidades.findById(id).orElseThrow();
    return WebActions.run(flash,"/unidades/"+id,"Unidade atualizada.",()->{String serie=serie(numeroSerie);Long usuario=(Long)sessao.getAttribute("usuarioId");
      if(unidades.existsByProdutoIdAndNumeroSerieIgnoreCaseAndIdNot(u.getProdutoId(),serie,id))throw new IllegalArgumentException("O número de série "+serie+" já está cadastrado neste item.");
      boolean trocouModelo=!java.util.Objects.equals(u.getModeloId(),modeloId);
      if(trocouModelo&&"EM_ESTOQUE".equals(u.getSituacao()))validarSaldo(u.getProdutoId(),modeloId,0);
      if(!serie.equals(u.getNumeroSerie()))auditoria.registrar(usuario,"unidade_serializada",id,"número de série",u.getNumeroSerie(),serie);
      if(trocouModelo)auditoria.registrar(usuario,"unidade_serializada",id,"modelo",nomeModelo(u.getModeloId()),nomeModelo(modeloId));
      u.corrigirNumeroSerie(serie);u.definirModelo(modeloId);return unidades.save(u);});}
  @PostMapping("/unidades/{id}/excluir") public String excluir(@PathVariable Long id,HttpSession sessao,org.springframework.web.servlet.mvc.support.RedirectAttributes flash){
    var u=unidades.findById(id).orElseThrow();
    if(!"EM_ESTOQUE".equals(u.getSituacao())||u.getAtendimentoId()!=null){flash.addFlashAttribute("erro","Só é possível excluir unidade que está em estoque e sem atendimento.");return "redirect:/unidades/"+id;}
    auditoria.registrar((Long)sessao.getAttribute("usuarioId"),"unidade_serializada",id,"exclusão",u.getNumeroSerie(),null);unidades.delete(u);
    flash.addFlashAttribute("sucesso","Unidade "+u.getNumeroSerie()+" excluída.");return "redirect:/estoque/"+u.getProdutoId()+"#unidades";}
  private static String serie(String s){String v=s==null?"":s.trim().toUpperCase(Locale.ROOT);if(v.isEmpty())throw new IllegalArgumentException("Informe o número de série.");return v;}
  private String nomeModelo(Long modeloId){return modeloId==null?"Sem modelo":modelos.findById(modeloId).map(ModeloProdutoJpaEntity::getNome).orElse("Modelo #"+modeloId);}
  /** Regra: unidades em estoque nunca passam do saldo físico (do item e, se houver, do modelo). */
  private void validarSaldo(Long produtoId,Long modeloId,int ajuste){
    var p=produtos.findById(produtoId).orElseThrow(()->new IllegalArgumentException("Item não encontrado."));
    if(!p.serialized())throw new IllegalArgumentException("Este item não controla número de série. Ative em Editar cadastro.");
    long saldo=p.stockOnHand().longValue();long usadas=unidades.countByProdutoIdAndSituacao(produtoId,"EM_ESTOQUE")+ajuste;
    if(usadas>=saldo)throw new IllegalArgumentException("O saldo em estoque é "+saldo+" e já há "+usadas+" número(s) de série cadastrado(s). Para cadastrar outro, registre antes a entrada ou ajuste o saldo.");
    if(modeloId!=null){var m=modelosDominio.findById(modeloId).orElseThrow(()->new IllegalArgumentException("Modelo não encontrado."));long sm=m.estoqueAtual().longValue();long um=unidades.countByProdutoIdAndModeloIdAndSituacao(produtoId,modeloId,"EM_ESTOQUE");
      if(um>=sm)throw new IllegalArgumentException("O modelo "+m.nome()+" tem saldo "+sm+" e já possui "+um+" número(s) de série.");}}
  @GetMapping("/unidades/{id}") public String detalhe(@PathVariable Long id,Model model){var u=unidades.findById(id).orElseThrow();model.addAttribute("unidade",u);model.addAttribute("modelos",modelos.findByProdutoIdAndAtivoTrueOrderByNomeAsc(u.getProdutoId()));model.addAttribute("historico",auditorias.findByEntidadeAndEntidadeIdOrderByAlteradoEmDesc("unidade_serializada",id));model.addAttribute("fotos",fotos.findByUnidadeIdOrderByEnviadaEmDesc(id));return "unidade-serializada";}
  @PostMapping("/unidades/{id}/fotos") public String foto(@PathVariable Long id,@RequestParam String momento,@RequestParam(name="arquivos") java.util.List<MultipartFile> arquivos,@RequestParam(required=false) String legenda,HttpSession sessao,org.springframework.web.servlet.mvc.support.RedirectAttributes flash){
    var enviadas=arquivos==null?0:arquivos.stream().filter(a->!a.isEmpty()).count();
    try{if(enviadas==0)throw new IllegalArgumentException("Selecione pelo menos uma foto.");for(MultipartFile arquivo:arquivos)if(!arquivo.isEmpty())servicoFotos.enviar(id,momento,arquivo.getBytes(),legenda,(String)sessao.getAttribute("usuario"));flash.addFlashAttribute("sucesso",enviadas==1?"Foto salva.":enviadas+" fotos salvas.");}
    catch(Exception e){flash.addFlashAttribute("erro","As fotos não foram salvas: "+e.getMessage());}
    return "redirect:/unidades/"+id;}
  @GetMapping("/fotos-unidade/{id}") public ResponseEntity<byte[]> fotoArquivo(@PathVariable Long id){var f=fotos.findById(id).orElseThrow();String tipo=f.getArquivo().toLowerCase(Locale.ROOT).endsWith(".png")?"image/png":f.getArquivo().toLowerCase(Locale.ROOT).endsWith(".webp")?"image/webp":"image/jpeg";return ResponseEntity.ok().contentType(MediaType.parseMediaType(tipo)).header("X-Content-Type-Options","nosniff").body(servicoFotos.ler(f.getArquivo()));}
}

package br.com.estoque.adapter.in.web;

import br.com.estoque.adapter.out.persistence.ServicoAuditoria;
import br.com.estoque.adapter.out.persistence.SpringDataServiceTypeRepository;
import br.com.estoque.application.port.in.*;
import br.com.estoque.domain.catalog.*;
import br.com.estoque.domain.fieldservice.ReferenciaFotoItemAtendimento;
import br.com.estoque.domain.inventory.ItemCondition;
import br.com.estoque.domain.media.Photo;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static br.com.estoque.adapter.in.web.TelaViews.*;
import static br.com.estoque.adapter.in.web.WebActions.*;
import static org.springframework.http.HttpStatus.NOT_FOUND;

/** Atendimentos: abertura com saída de itens, retirada, devolução, uso no cliente e encerramento. */
@Controller
public class AtendimentoController {
  private final FieldServiceUseCase fieldService; private final DispatchTechnicianUseCase dispatch; private final GetDashboardUseCase dashboard;
  private final ManageRegistryUseCase registry; private final PhotoUseCase photos; private final SpringDataServiceTypeRepository serviceTypes;
  private final ServicoAuditoria auditoria; private final TelaViews telas; private final PosseTecnicoUseCase posses;

  public AtendimentoController(FieldServiceUseCase fieldService,DispatchTechnicianUseCase dispatch,GetDashboardUseCase dashboard,ManageRegistryUseCase registry,
                               PhotoUseCase photos,SpringDataServiceTypeRepository serviceTypes,ServicoAuditoria auditoria,TelaViews telas,PosseTecnicoUseCase posses){
    this.fieldService=fieldService;this.dispatch=dispatch;this.dashboard=dashboard;this.registry=registry;this.photos=photos;this.serviceTypes=serviceTypes;this.auditoria=auditoria;this.telas=telas;this.posses=posses;
  }

  @GetMapping("/atendimentos") public String calls(Model model){
    Map<Long,ProductView> products=telas.produtos();
    model.addAttribute("pagina","atendimentos");model.addAttribute("atendimentos",telas.callViews(products));
    model.addAttribute("funcionarios",registry.employees().stream().filter(e->e.active()).toList());model.addAttribute("clientes",registry.clients());
    model.addAttribute("produtos",ativosPorNome(products));model.addAttribute("tiposItem",ItemKind.values());model.addAttribute("tiposAtendimento",serviceTypes.findByAtivoTrueOrderByNomeAsc());
    return "atendimentos";
  }
  @GetMapping("/atendimentos/{id}") public String call(@PathVariable Long id,Model model){
    Map<Long,ProductView> products=telas.produtos();
    model.addAttribute("pagina","atendimentos");model.addAttribute("a",atendimento(id,products));model.addAttribute("tiposItem",ItemKind.values());model.addAttribute("tiposAtendimento",serviceTypes.findByAtivoTrueOrderByNomeAsc());
    model.addAttribute("fotos",photos.of(new Photo.Owner(Photo.OwnerType.DEVOLUCAO,id))); model.addAttribute("fotosSaida",photos.of(new Photo.Owner(Photo.OwnerType.RETIRADA,id)));
    model.addAttribute("funcionarios",telas.funcionariosAtivos());
    model.addAttribute("produtos",ativosPorNome(products));
    // Itens de entregas a técnicos que foram relacionados a este atendimento.
    List<DeEntrega> deEntregas=new ArrayList<>();
    for(var p:posses.listar())for(var i:p.itens())for(var at:i.atendimentos())if(at.atendimentoId().equals(id))deEntregas.add(new DeEntrega(p.id(),products.get(i.productId()),at.quantidade()));
    model.addAttribute("deEntregas",deEntregas);
    return "atendimento";
  }
  @GetMapping("/atendimentos/{id}/retirada") public String withdrawalPage(@PathVariable Long id,Model model){return movementPage(id,model,"retirada");}
  @GetMapping("/atendimentos/{id}/devolucao") public String returnPage(@PathVariable Long id,Model model){return movementPage(id,model,"devolucao");}
  private String movementPage(Long id,Model model,String pagina){
    Map<Long,ProductView> products=telas.produtos();
    model.addAttribute("pagina","atendimentos");model.addAttribute("a",atendimento(id,products));model.addAttribute("modo",pagina);
    model.addAttribute("dataAgora",LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")));
    model.addAttribute("tiposItem",ItemKind.values());model.addAttribute("tiposAtendimento",serviceTypes.findByAtivoTrueOrderByNomeAsc());
    model.addAttribute("fotos",photos.of(new Photo.Owner(pagina.equals("retirada")?Photo.OwnerType.RETIRADA:Photo.OwnerType.DEVOLUCAO,id)));
    model.addAttribute("funcionarios",telas.funcionariosAtivos());model.addAttribute("produtos",ativosPorNome(products));
    model.addAttribute("disponiveis",telas.seriesEmEstoque());
    return pagina.equals("retirada")?"atendimento-retirada":"atendimento-devolucao";
  }
  private CallView atendimento(Long id,Map<Long,ProductView> products){return telas.callViews(products).stream().filter(c->c.id().equals(id)).findFirst().orElseThrow(()->new ResponseStatusException(NOT_FOUND));}

  /** Linhas do formulário chegam como listas paralelas (itemId[i], quantidade[i]); linhas sem item são ignoradas. */
  @PostMapping("/atendimentos") public String openCall(@RequestParam(name="funcionarioId",required=false) List<Long> funcionarioIds,@RequestParam(required=false) Long clienteId,@RequestParam(required=false) String tipo,@RequestParam(required=false) java.time.LocalDate dataAtendimento,@RequestParam(required=false) String descricao,
                                                       @RequestParam(name="responsavel",required=false) List<String> responsaveis,@RequestParam(name="itemId",required=false) List<Long> itemIds,@RequestParam(name="quantidade",required=false) List<BigDecimal> quantities,@RequestParam(name="foto",required=false) List<MultipartFile> fotos,RedirectAttributes flash){
    List<DispatchTechnicianUseCase.Item> items=new ArrayList<>();
    for(int i=0;itemIds!=null&&i<itemIds.size();i++) if(itemIds.get(i)!=null) items.add(new DispatchTechnicianUseCase.Item(itemIds.get(i),quantities!=null&&i<quantities.size()?quantities.get(i):null));
    try{
      String responsavel=responsaveis==null?"":responsaveis.stream().filter(Objects::nonNull).filter(s->!s.isBlank()).collect(Collectors.joining(", "));
      var call=dispatch.dispatch(new DispatchTechnicianUseCase.Command(funcionarioIds==null?List.of():funcionarioIds.stream().filter(Objects::nonNull).toList(),clienteId,dataAtendimento,tipo,descricao,responsavel,items));
      for(int i=0;i<items.size()&&fotos!=null&&i<fotos.size();i++){byte[] b=bytes(fotos.get(i));if(b!=null)photos.upload(new Photo.Owner(Photo.OwnerType.RETIRADA,new ReferenciaFotoItemAtendimento(call.id(),items.get(i).productId()).idDonoArmazenamento()),b,"Saída: item "+items.get(i).productId(),responsavel);}
      flash.addFlashAttribute("sucesso",items.isEmpty()?"Atendimento aberto.":"Saída registrada: "+items.size()+(items.size()==1?" item":" itens")+" com o técnico.");return "redirect:/atendimentos/"+call.id();
    }
    catch(IllegalArgumentException|InsufficientStockException|ProductNotFoundException e){flash.addFlashAttribute("erro",e.getMessage());return "redirect:/atendimentos";}
  }
  /** Foto opcional do estado do item na saída; se só a foto falhar, a retirada continua registrada. */
  @PostMapping("/atendimentos/{id}/retirar") public String withdraw(@PathVariable Long id,@ModelAttribute ItemForm f,@RequestParam(required=false) MultipartFile foto,RedirectAttributes flash){
    String target=run(flash,"/atendimentos/"+id,"Retirada registrada.",()->fieldService.withdraw(id,f.productId(),f.quantidade(),f.responsavel(),f.tecnicoId(),f.ocorridoEm(),f.listaSeries()));
    anexarFoto(flash,id,f,foto,Photo.OwnerType.RETIRADA,"Saída","Retirada");
    return target;
  }
  /** Foto opcional do estado do item na volta; se só a foto falhar, a devolução continua registrada. */
  @PostMapping("/atendimentos/{id}/devolver") public String giveBack(@PathVariable Long id,@ModelAttribute ItemForm f,@RequestParam(required=false) MultipartFile foto,RedirectAttributes flash){
    String target=run(flash,"/atendimentos/"+id,"Devolução registrada.",()->fieldService.giveBack(id,f.productId(),f.quantidade(),f.responsavel(),f.tecnicoId(),Boolean.TRUE.equals(f.defeito())?ItemCondition.DEFEITO:null,f.ocorridoEm(),f.listaSeries()));
    anexarFoto(flash,id,f,foto,Photo.OwnerType.DEVOLUCAO,"Devolução","Devolução");
    return target;
  }
  private void anexarFoto(RedirectAttributes flash,Long id,ItemForm f,MultipartFile foto,Photo.OwnerType tipo,String legenda,String acao){
    byte[] content=bytes(foto);
    if(content==null||flash.getFlashAttributes().containsKey("erro"))return;
    String item=dashboard.execute().products().stream().filter(p->p.id().equals(f.productId())).map(Product::name).findFirst().orElse("item");
    try{photos.upload(new Photo.Owner(tipo,new ReferenciaFotoItemAtendimento(id,f.productId()).idDonoArmazenamento()),content,legenda+": "+item,f.responsavel());flash.addFlashAttribute("sucesso",acao+" registrada com foto.");}
    catch(IllegalArgumentException e){flash.addFlashAttribute("erro",acao+" registrada, mas a foto não foi salva: "+e.getMessage());}
  }
  @PostMapping("/atendimentos/{id}/editar-devolucao") public String editReturn(@PathVariable Long id,@ModelAttribute ItemForm f,jakarta.servlet.http.HttpSession sessao,RedirectAttributes flash){
    return run(flash,"/atendimentos/"+id,"Devolução atualizada.",()->{
      var antigo=fieldService.all().stream().filter(x->x.id().equals(id)).findFirst().orElseThrow().items().stream().filter(x->x.productId().equals(f.productId())).findFirst().orElseThrow();
      BigDecimal nova=Boolean.TRUE.equals(f.desfazer())?BigDecimal.ZERO:f.quantidade();
      auditoria.registrar((Long)sessao.getAttribute("usuarioId"),"atendimento_item",id,"devolvido:"+f.productId(),antigo.returned().toString(),nova.toString());
      return fieldService.editarDevolucao(id,f.productId(),nova,f.responsavel(),Boolean.TRUE.equals(f.defeito())?ItemCondition.DEFEITO:null);
    });
  }
  @PostMapping("/atendimentos/{id}/usar") public String use(@PathVariable Long id,@ModelAttribute ItemForm f,RedirectAttributes flash){return run(flash,"/atendimentos/"+id,"Uso no cliente registrado.",()->fieldService.use(id,f.productId(),f.quantidade(),f.tecnicoId()));}
  @PostMapping("/atendimentos/{id}/encerrar") public String close(@PathVariable Long id,RedirectAttributes flash){return run(flash,"/atendimentos/"+id,"Atendimento encerrado.",()->fieldService.close(id));}
  @PostMapping("/atendimentos/{id}/reabrir") public String reopen(@PathVariable Long id,RedirectAttributes flash){return run(flash,"/atendimentos/"+id,"Atendimento reaberto para correção.",()->fieldService.reopen(id));}
  @PostMapping("/atendimentos/{id}/editar-dados") public String editCallData(@PathVariable Long id,@RequestParam java.time.LocalDate dataAtendimento,@RequestParam String tipo,jakarta.servlet.http.HttpSession sessao,RedirectAttributes flash){
    return run(flash,"/atendimentos/"+id,"Dados do atendimento atualizados.",()->{
      var antigo=fieldService.all().stream().filter(x->x.id().equals(id)).findFirst().orElseThrow();Long usuario=(Long)sessao.getAttribute("usuarioId");
      auditoria.registrar(usuario,"atendimento",id,"data_atendimento",antigo.dataAtendimento().toString(),dataAtendimento.toString());
      auditoria.registrar(usuario,"atendimento",id,"tipo",antigo.tipo(),tipo);
      return fieldService.editarDados(id,dataAtendimento,tipo);
    });
  }

  public record DeEntrega(Long entregaId,ProductView produto,BigDecimal quantidade){}
  public record ItemForm(Long productId,BigDecimal quantidade,String responsavel,Boolean defeito,Boolean desfazer,LocalDateTime ocorridoEm,String dataRetirada,String horaRetirada,String dataDevolucao,String horaDevolucao,Long tecnicoId,String series){
    List<String> listaSeries(){return series==null?List.of():Arrays.asList(series.split("[\r\n,;]+"));}
    public LocalDateTime ocorridoEm(){
      if(ocorridoEm!=null)return ocorridoEm;
      String data=dataRetirada!=null?dataRetirada:dataDevolucao; String hora=horaRetirada!=null?horaRetirada:horaDevolucao;
      if(data==null||data.isBlank()||hora==null||hora.isBlank())return LocalDateTime.now();
      return LocalDateTime.of(java.time.LocalDate.parse(data),java.time.LocalTime.parse(hora));
    }
  }
}

package br.com.estoque.adapter.in.web;

import br.com.estoque.application.port.in.*;
import br.com.estoque.domain.catalog.Product;
import br.com.estoque.domain.media.Photo;
import br.com.estoque.domain.purchasing.*;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static br.com.estoque.adapter.in.web.WebActions.*;
import static org.springframework.http.HttpStatus.NOT_FOUND;

/** Recebimento de NF-e e pendências com fornecedor. */
@Controller
public class RecebimentoController {
  private final ReceivingUseCase receiving; private final SupplierClaimUseCase claims; private final CatalogQuery catalog; private final PhotoUseCase photos;
  public RecebimentoController(ReceivingUseCase receiving,SupplierClaimUseCase claims,CatalogQuery catalog,PhotoUseCase photos){this.receiving=receiving;this.claims=claims;this.catalog=catalog;this.photos=photos;}

  @GetMapping("/recebimentos") public String list(Model model){
    model.addAttribute("pagina","recebimentos");
    model.addAttribute("recebimentos",receiving.all());model.addAttribute("fornecedores",suppliers());
    return "recebimentos";
  }
  @PostMapping("/recebimentos") public String upload(@RequestParam(required=false) MultipartFile xml,RedirectAttributes flash){
    try{
      GoodsReceipt r=receiving.importInvoice(bytes(xml));
      long pending=r.lines().stream().filter(l->!l.mapped()).count();
      flash.addFlashAttribute("sucesso",pending==0?"NF importada. Confira as quantidades e confirme.":"NF importada. Vincule "+pending+(pending==1?" linha":" linhas")+" a itens do estoque.");
      return "redirect:/recebimentos/"+r.id();
    }catch(IllegalArgumentException e){flash.addFlashAttribute("erro",e.getMessage());return "redirect:/recebimentos";}
  }
  @GetMapping("/recebimentos/{id}") public String detail(@PathVariable Long id,Model model){
    GoodsReceipt r=receiving.find(id).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
    model.addAttribute("pagina","recebimentos");model.addAttribute("r",r);
    model.addAttribute("fornecedor",suppliers().get(r.supplierId()));
    model.addAttribute("itens",catalog.products().stream().collect(Collectors.toMap(Product::id,Function.identity())));
    model.addAttribute("produtos",catalog.products().stream().filter(Product::active).toList());
    // Pendências abertas deste fornecedor, por item: as candidatas a "esta linha é a reposição de...".
    model.addAttribute("pendenciasPorItem",claims.all().stream().filter(c->c.status()==SupplierClaim.Status.ABERTA&&c.supplierId().equals(r.supplierId()))
      .collect(Collectors.groupingBy(SupplierClaim::productId)));
    model.addAttribute("tiposExcecao",SupplierClaim.Type.values());
    model.addAttribute("fotos",photos.of(new Photo.Owner(Photo.OwnerType.RECEBIMENTO,id)));
    return "recebimento";
  }
  @PostMapping("/recebimentos/{id}/linhas/{n}/vincular") public String map(@PathVariable Long id,@PathVariable int n,@RequestParam(required=false) Long itemId,@RequestParam(required=false) BigDecimal fator,RedirectAttributes flash){
    return run(flash,back(id,n),"Linha "+n+" vinculada.",()->receiving.map(id,n,itemId,fator));
  }
  @PostMapping("/recebimentos/{id}/linhas/{n}/excecoes") public String issue(@PathVariable Long id,@PathVariable int n,@RequestParam(required=false) SupplierClaim.Type tipo,@RequestParam(required=false) BigDecimal quantidade,
                                                                           @RequestParam(required=false) String series,@RequestParam(required=false) String observacao,RedirectAttributes flash){
    return run(flash,back(id,n),"Exceção registrada na linha "+n+".",()->receiving.registerIssue(id,n,new GoodsReceipt.Issue(tipo,quantidade,lines(series),observacao)));
  }
  @PostMapping("/recebimentos/{id}/linhas/{n}/limpar-excecoes") public String clearIssues(@PathVariable Long id,@PathVariable int n,RedirectAttributes flash){
    return run(flash,back(id,n),"Exceções da linha "+n+" removidas.",()->receiving.clearIssues(id,n));
  }
  @PostMapping("/recebimentos/{id}/linhas/{n}/reposicao") public String fulfills(@PathVariable Long id,@PathVariable int n,@RequestParam(required=false) Long pendenciaId,RedirectAttributes flash){
    return run(flash,back(id,n),pendenciaId==null?"Linha "+n+" deixou de ser reposição.":"Linha "+n+" marcada como reposição da pendência #"+pendenciaId+".",()->receiving.fulfills(id,n,pendenciaId));
  }
  @PostMapping("/recebimentos/{id}/confirmar") public String confirm(@PathVariable Long id,@RequestParam(required=false) String recebidoPor,RedirectAttributes flash){
    return run(flash,"/recebimentos/"+id,"Recebimento confirmado: estoque atualizado e pendências abertas.",()->receiving.confirm(id,recebidoPor));
  }
  @GetMapping("/recebimentos/{id}/xml") public ResponseEntity<byte[]> xml(@PathVariable Long id){
    GoodsReceipt r=receiving.find(id).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
    return ResponseEntity.ok().contentType(MediaType.APPLICATION_XML)
      .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename("NFe"+r.accessKey()+".xml").build().toString()).body(receiving.invoiceXml(id));
  }

  @GetMapping("/pendencias") public String claimsPage(Model model){
    model.addAttribute("pagina","pendencias");
    model.addAttribute("pendencias",claims.all());model.addAttribute("fornecedores",suppliers());
    model.addAttribute("itens",catalog.products().stream().collect(Collectors.toMap(Product::id,Function.identity())));
    model.addAttribute("produtos",catalog.products().stream().filter(Product::active).toList());
    model.addAttribute("recebimentos",receiving.all().stream().collect(Collectors.toMap(GoodsReceipt::id,GoodsReceipt::documentLabel)));
    return "pendencias";
  }
  @PostMapping("/pendencias/garantia") public String warranty(@RequestParam(required=false) Long fornecedorId,@RequestParam(required=false) Long itemId,@RequestParam(required=false) BigDecimal quantidade,
                                                             @RequestParam(required=false) String enviadoPor,@RequestParam(required=false) String observacao,RedirectAttributes flash){
    return run(flash,"/pendencias","Item enviado para garantia e pendência aberta.",()->claims.sendToWarranty(fornecedorId,itemId,quantidade,enviadoPor,observacao));
  }
  @PostMapping("/pendencias/{id}/credito") public String credit(@PathVariable Long id,@RequestParam(required=false) String nota,RedirectAttributes flash){
    return run(flash,"/pendencias","Pendência #"+id+" encerrada com crédito.",()->claims.settleWithCredit(id,nota));
  }
  @PostMapping("/pendencias/{id}/cancelar") public String cancel(@PathVariable Long id,@RequestParam(required=false) String nota,RedirectAttributes flash){
    return run(flash,"/pendencias","Pendência #"+id+" cancelada.",()->claims.cancel(id,nota));
  }

  private Map<Long,Supplier> suppliers(){return receiving.suppliers().stream().collect(Collectors.toMap(Supplier::id,Function.identity()));}
  private static String back(Long id,int line){return "/recebimentos/"+id+"#linha-"+line;}
  private static List<String> lines(String text){return text==null?List.of():Arrays.stream(text.split("[\\r\\n,;]+")).map(String::trim).filter(s->!s.isEmpty()).toList();}
}

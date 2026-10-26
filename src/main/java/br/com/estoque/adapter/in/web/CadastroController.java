package br.com.estoque.adapter.in.web;

import br.com.estoque.adapter.out.persistence.CategoriaJpaEntity;
import br.com.estoque.adapter.out.persistence.MotivoMovimentoJpaEntity;
import br.com.estoque.adapter.out.persistence.SpringDataMotivoMovimentoRepository;
import br.com.estoque.domain.inventory.MovementReason;
import br.com.estoque.domain.inventory.MovementType;
import br.com.estoque.adapter.out.persistence.ServiceTypeJpaEntity;
import br.com.estoque.adapter.out.persistence.SpringDataCategoriaRepository;
import br.com.estoque.adapter.out.persistence.SpringDataProductRepository;
import org.springframework.transaction.support.TransactionTemplate;
import br.com.estoque.adapter.out.persistence.ServicoAuditoria;
import br.com.estoque.adapter.out.persistence.SpringDataServiceTypeRepository;
import br.com.estoque.application.port.in.CatalogQuery;
import br.com.estoque.application.port.in.ManageRegistryUseCase;
import br.com.estoque.application.port.out.ManufacturerRepositoryPort;
import br.com.estoque.application.port.out.SupplierRepositoryPort;
import br.com.estoque.application.port.in.ReceivingUseCase;
import br.com.estoque.domain.purchasing.Cnpj;
import br.com.estoque.domain.purchasing.GoodsReceipt;
import br.com.estoque.domain.purchasing.Supplier;
import br.com.estoque.domain.catalog.Manufacturer;
import br.com.estoque.domain.people.Client;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.*;
import java.util.stream.Collectors;

import static br.com.estoque.adapter.in.web.TelaViews.*;
import static br.com.estoque.adapter.in.web.WebActions.run;

/** Cadastros simples: funcionários, clientes, fornecedores, fabricantes, categorias, motivos e tipos de atendimento. */
@Controller
public class CadastroController {
  private final ManageRegistryUseCase registry; private final SpringDataServiceTypeRepository serviceTypes; private final ServicoAuditoria auditoria; private final TelaViews telas;
  private final ManufacturerRepositoryPort fabricantes; private final CatalogQuery catalog;
  private final SpringDataCategoriaRepository categorias; private final SpringDataProductRepository produtosRepo; private final TransactionTemplate tx; private final SpringDataMotivoMovimentoRepository motivos;
  private final SupplierRepositoryPort fornecedores; private final ReceivingUseCase receiving;
  public CadastroController(ManageRegistryUseCase registry,SpringDataServiceTypeRepository serviceTypes,ServicoAuditoria auditoria,TelaViews telas,ManufacturerRepositoryPort fabricantes,CatalogQuery catalog,
                            SpringDataCategoriaRepository categorias,SpringDataProductRepository produtosRepo,TransactionTemplate tx,SpringDataMotivoMovimentoRepository motivos,
                            SupplierRepositoryPort fornecedores,ReceivingUseCase receiving){
    this.registry=registry;this.serviceTypes=serviceTypes;this.auditoria=auditoria;this.telas=telas;this.fabricantes=fabricantes;this.catalog=catalog;this.categorias=categorias;this.produtosRepo=produtosRepo;this.tx=tx;this.motivos=motivos;this.fornecedores=fornecedores;this.receiving=receiving;
  }

  @GetMapping("/funcionarios") public String employees(Model model){
    List<CallView> calls=telas.callViews(telas.produtos());
    model.addAttribute("pagina","funcionarios");model.addAttribute("funcionarios",registry.employees().stream().map(e->employeeView(e,calls)).sorted(Comparator.comparing(EmployeeView::nome)).toList());
    return "funcionarios";
  }
  @PostMapping("/funcionarios") public String createEmployee(@RequestParam String nome,@RequestParam(required=false) String telefone,@RequestParam(defaultValue="false") boolean tecnico,RedirectAttributes flash){return run(flash,"/funcionarios","Funcionário cadastrado.",()->registry.createEmployee(nome,telefone,tecnico));}
  @PostMapping("/funcionarios/{id}/tecnico") public String toggleTechnician(@PathVariable Long id,RedirectAttributes flash){return run(flash,"/funcionarios","Função atualizada.",()->registry.alternarTecnico(id));}

  @GetMapping("/clientes") public String clients(Model model){
    model.addAttribute("pagina","clientes");model.addAttribute("clientes",registry.clients().stream().sorted(Comparator.comparing(Client::name)).toList());
    return "clientes";
  }
  @PostMapping("/clientes") public String createClient(@RequestParam String nome,@RequestParam(required=false) String documento,@RequestParam(required=false) String endereco,@RequestParam(required=false) String telefone,RedirectAttributes flash){return run(flash,"/clientes","Cliente cadastrado.",()->registry.createClient(nome,documento,endereco,telefone));}
  @PostMapping("/clientes/{id}") public String updateClient(@PathVariable Long id,@RequestParam String nome,@RequestParam(required=false) String documento,@RequestParam(required=false) String endereco,@RequestParam(required=false) String telefone,RedirectAttributes flash){return run(flash,"/clientes","Cliente atualizado.",()->registry.updateClient(id,nome,documento,endereco,telefone));}
  @PostMapping("/clientes/{id}/excluir") public String deleteClient(@PathVariable Long id,RedirectAttributes flash){return run(flash,"/clientes","Cliente excluído.",()->{registry.deleteClient(id);return null;});}

  @GetMapping("/fornecedores") public String suppliers(Model model){
    model.addAttribute("pagina","fornecedores");
    model.addAttribute("fornecedores",fornecedores.findAll().stream().sorted(Comparator.comparing(Supplier::name,String.CASE_INSENSITIVE_ORDER)).toList());
    // Notas de cada fornecedor, a mais recente primeiro.
    model.addAttribute("notasPorFornecedor",receiving.all().stream().filter(r->r.supplierId()!=null)
      .sorted(Comparator.comparing(GoodsReceipt::issuedAt,Comparator.nullsLast(Comparator.reverseOrder()))).collect(Collectors.groupingBy(GoodsReceipt::supplierId,LinkedHashMap::new,Collectors.toList())));
    return "fornecedores";
  }
  @PostMapping("/fornecedores") public String createSupplier(@RequestParam String cnpj,@RequestParam String nome,@RequestParam(required=false) String telefone,@RequestParam(required=false) String email,RedirectAttributes flash){
    return run(flash,"/fornecedores","Fornecedor cadastrado.",()->{
      Cnpj c=new Cnpj(cnpj);
      if(fornecedores.findByCnpj(c).isPresent())throw new IllegalArgumentException("Já existe um fornecedor com o CNPJ "+c.formatted()+".");
      return fornecedores.save(Supplier.create(c,nome,vazio(telefone),vazio(email)));
    });
  }
  /** O CNPJ não muda: é por ele que a NF-e encontra o fornecedor. */
  @PostMapping("/fornecedores/{id}") public String updateSupplier(@PathVariable Long id,@RequestParam String nome,@RequestParam(required=false) String telefone,@RequestParam(required=false) String email,HttpSession sessao,RedirectAttributes flash){
    return run(flash,"/fornecedores","Fornecedor atualizado.",()->{
      var f=fornecedores.findById(id).orElseThrow(()->new IllegalArgumentException("Fornecedor não encontrado."));
      auditoria.registrar((Long)sessao.getAttribute("usuarioId"),"fornecedor",id,"cadastro",f.name()+" · "+f.phone()+" · "+f.email(),nome.trim()+" · "+vazio(telefone)+" · "+vazio(email));
      return fornecedores.save(new Supplier(id,f.cnpj(),nome,vazio(telefone),vazio(email)));
    });
  }
  private static String vazio(String v){return v==null||v.isBlank()?null:v.trim();}

  @GetMapping("/fabricantes") public String manufacturers(Model model){
    model.addAttribute("pagina","fabricantes");
    model.addAttribute("fabricantes",fabricantes.findAll().stream().sorted(Comparator.comparing(Manufacturer::name)).toList());
    model.addAttribute("itensPorFabricante",catalog.products().stream().filter(p->p.manufacturer()!=null).collect(Collectors.groupingBy(p->p.manufacturer().id(),Collectors.counting())));
    return "fabricantes";
  }
  @PostMapping("/fabricantes") public String createManufacturer(@RequestParam String nome,RedirectAttributes flash){
    return run(flash,"/fabricantes","Fabricante cadastrado.",()->{if(fabricantes.findByName(Manufacturer.normalize(nome)).isPresent())throw new IllegalArgumentException("Já existe o fabricante "+Manufacturer.normalize(nome)+".");return fabricantes.save(new Manufacturer(null,nome));});
  }
  /** Renomear vale para todos os itens desse fabricante. */
  @PostMapping("/fabricantes/{id}") public String renameManufacturer(@PathVariable Long id,@RequestParam String nome,HttpSession sessao,RedirectAttributes flash){
    return run(flash,"/fabricantes","Fabricante renomeado.",()->{
      var antigo=fabricantes.findAll().stream().filter(f->f.id().equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Fabricante não encontrado."));
      var outro=fabricantes.findByName(Manufacturer.normalize(nome));
      if(outro.isPresent()&&!outro.get().id().equals(id))throw new IllegalArgumentException("Já existe o fabricante "+outro.get().name()+".");
      auditoria.registrar((Long)sessao.getAttribute("usuarioId"),"fabricante",id,"nome",antigo.name(),Manufacturer.normalize(nome));
      return fabricantes.save(new Manufacturer(id,nome));
    });
  }

  @GetMapping("/categorias") public String categories(Model model){
    // Categorias que só existem nos itens (cadastradas antes desta tela) entram na lista ao abrir.
    var cadastradas=categorias.findAll().stream().map(c->c.getNome().toLowerCase()).collect(Collectors.toSet());
    telas.categorias().stream().filter(c->!cadastradas.contains(c.toLowerCase())).forEach(c->categorias.save(new CategoriaJpaEntity(c)));
    model.addAttribute("pagina","categorias");model.addAttribute("categorias",categorias.findAllByOrderByNomeAsc());
    model.addAttribute("itensPorCategoria",catalog.products().stream().filter(p->p.category()!=null&&!p.category().isBlank()).collect(Collectors.groupingBy(p->p.category().trim().toLowerCase(),Collectors.counting())));
    return "categorias";
  }
  @PostMapping("/categorias") public String createCategory(@RequestParam String nome,RedirectAttributes flash){
    return run(flash,"/categorias","Categoria cadastrada.",()->{if(nome.isBlank())throw new IllegalArgumentException("Informe o nome.");if(categorias.findByNomeIgnoreCase(nome.trim()).isPresent())throw new IllegalArgumentException("Já existe a categoria "+nome.trim()+".");return categorias.save(new CategoriaJpaEntity(nome));});
  }
  /** Renomear vale para todos os itens da categoria, na mesma transação. */
  @PostMapping("/categorias/{id}") public String renameCategory(@PathVariable Long id,@RequestParam String nome,HttpSession sessao,RedirectAttributes flash){
    return run(flash,"/categorias","Categoria renomeada.",()->tx.execute(st->{
      if(nome.isBlank())throw new IllegalArgumentException("Informe o nome.");
      var c=categorias.findById(id).orElseThrow(()->new IllegalArgumentException("Categoria não encontrada."));
      var outra=categorias.findByNomeIgnoreCase(nome.trim());
      if(outra.isPresent()&&!outra.get().getId().equals(id))throw new IllegalArgumentException("Já existe a categoria "+outra.get().getNome()+".");
      String antigo=c.getNome();c.renomear(nome);categorias.save(c);produtosRepo.renomearCategoria(antigo.trim(),nome.trim());
      auditoria.registrar((Long)sessao.getAttribute("usuarioId"),"categoria",id,"nome",antigo,nome.trim());
      return c;
    }));
  }
  @PostMapping("/categorias/{id}/excluir") public String deleteCategory(@PathVariable Long id,RedirectAttributes flash){
    return run(flash,"/categorias","Categoria excluída.",()->{
      var c=categorias.findById(id).orElseThrow(()->new IllegalArgumentException("Categoria não encontrada."));
      if(catalog.products().stream().anyMatch(p->p.category()!=null&&p.category().trim().equalsIgnoreCase(c.getNome())))throw new IllegalArgumentException("Há itens nesta categoria. Mude a categoria deles antes de excluir.");
      categorias.delete(c);return null;
    });
  }

  /** Motivos do sistema que um motivo cadastrado pode seguir, e de que tipo cada um é (técnico e registros internos ficam de fora). */
  private static final Map<MovementReason,String> BASES=new LinkedHashMap<>(Map.of());
  static{BASES.put(MovementReason.COMPRA,"ENTRADA");BASES.put(MovementReason.DEVOLUCAO,"ENTRADA");BASES.put(MovementReason.REPOSICAO_FORNECEDOR,"ENTRADA");
    BASES.put(MovementReason.VENDA,"SAIDA");BASES.put(MovementReason.DEVOLUCAO_FORNECEDOR,"SAIDA");BASES.put(MovementReason.PERDA,"SAIDA");BASES.put(MovementReason.TRANSFERENCIA,"SAIDA");BASES.put(MovementReason.AJUSTE_MANUAL,"AMBOS");}
  private static MovementReason base(MovementReason b,MovementType tipo){String t=BASES.get(b);if(t==null||!(t.equals("AMBOS")||t.equals(tipo.name())))throw new IllegalArgumentException("Esse \"funciona como\" não vale para "+(tipo==MovementType.ENTRADA?"entrada.":"saída."));return b;}
  @GetMapping("/motivos") public String reasons(Model model){model.addAttribute("pagina","motivos");model.addAttribute("motivos",motivos.findAllByOrderByTipoAscNomeAsc());model.addAttribute("bases",BASES);return "motivos";}
  @PostMapping("/motivos") public String createReason(@RequestParam String nome,@RequestParam MovementType tipo,@RequestParam MovementReason base,RedirectAttributes flash){
    return run(flash,"/motivos","Motivo cadastrado.",()->{if(nome.isBlank())throw new IllegalArgumentException("Informe o nome.");if(motivos.findByNomeIgnoreCaseAndTipo(nome.trim(),tipo).isPresent())throw new IllegalArgumentException("Já existe o motivo "+nome.trim()+".");return motivos.save(new MotivoMovimentoJpaEntity(nome,tipo,base(base,tipo)));});
  }
  @PostMapping("/motivos/{id}") public String updateReason(@PathVariable Long id,@RequestParam String nome,@RequestParam MovementReason base,HttpSession sessao,RedirectAttributes flash){
    return run(flash,"/motivos","Motivo atualizado.",()->{
      if(nome.isBlank())throw new IllegalArgumentException("Informe o nome.");
      var m=motivos.findById(id).orElseThrow(()->new IllegalArgumentException("Motivo não encontrado."));
      var outro=motivos.findByNomeIgnoreCaseAndTipo(nome.trim(),m.getTipo());
      if(outro.isPresent()&&!outro.get().getId().equals(id))throw new IllegalArgumentException("Já existe o motivo "+nome.trim()+".");
      auditoria.registrar((Long)sessao.getAttribute("usuarioId"),"motivo_movimento",id,"nome",m.getNome()+" · "+m.getBase(),nome.trim()+" · "+base);
      m.alterar(nome,base(base,m.getTipo()));return motivos.save(m);
    });
  }
  /** Desativar só tira da lista dos formulários; o histórico continua com o nome. */
  @PostMapping("/motivos/{id}/ativo") public String toggleReason(@PathVariable Long id,RedirectAttributes flash){return run(flash,"/motivos","Motivo atualizado.",()->{var m=motivos.findById(id).orElseThrow();m.alternarAtivo();return motivos.save(m);});}

  @GetMapping("/tipos-atendimento") public String serviceTypes(Model model){model.addAttribute("pagina","tipos-atendimento");model.addAttribute("tipos",serviceTypes.findByAtivoTrueOrderByNomeAsc());return "tipos-atendimento";}
  @PostMapping("/tipos-atendimento") public String createServiceType(@RequestParam String nome,HttpSession sessao,RedirectAttributes flash){
    return run(flash,"/atendimentos","Tipo de atendimento cadastrado.",()->{var salvo=serviceTypes.save(new ServiceTypeJpaEntity(nome));auditoria.registrar((Long)sessao.getAttribute("usuarioId"),"tipo_atendimento",salvo.getId(),"nome",null,nome);return salvo;});
  }
  @PostMapping("/tipos-atendimento/{id}") public String updateServiceType(@PathVariable Long id,@RequestParam String nome,HttpSession sessao,RedirectAttributes flash){
    return run(flash,"/tipos-atendimento","Tipo atualizado.",()->{var antigo=serviceTypes.findById(id).orElseThrow();auditoria.registrar((Long)sessao.getAttribute("usuarioId"),"tipo_atendimento",id,"nome",antigo.getNome(),nome);return serviceTypes.save(new ServiceTypeJpaEntity(id,nome));});
  }
  @PostMapping("/tipos-atendimento/{id}/excluir") public String deleteServiceType(@PathVariable Long id,HttpSession sessao,RedirectAttributes flash){
    return run(flash,"/tipos-atendimento","Tipo excluído.",()->{var antigo=serviceTypes.findById(id).orElseThrow();auditoria.registrar((Long)sessao.getAttribute("usuarioId"),"tipo_atendimento",id,"ativo",antigo.getNome(),"excluído");serviceTypes.deleteById(id);return null;});
  }
}

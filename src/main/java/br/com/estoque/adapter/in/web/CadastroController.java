package br.com.estoque.adapter.in.web;

import br.com.estoque.adapter.out.persistence.ServiceTypeJpaEntity;
import br.com.estoque.adapter.out.persistence.ServicoAuditoria;
import br.com.estoque.adapter.out.persistence.SpringDataServiceTypeRepository;
import br.com.estoque.application.port.in.ManageRegistryUseCase;
import br.com.estoque.domain.people.Client;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.*;

import static br.com.estoque.adapter.in.web.TelaViews.*;
import static br.com.estoque.adapter.in.web.WebActions.run;

/** Cadastros simples: funcionários, clientes e tipos de atendimento. */
@Controller
public class CadastroController {
  private final ManageRegistryUseCase registry; private final SpringDataServiceTypeRepository serviceTypes; private final ServicoAuditoria auditoria; private final TelaViews telas;
  public CadastroController(ManageRegistryUseCase registry,SpringDataServiceTypeRepository serviceTypes,ServicoAuditoria auditoria,TelaViews telas){this.registry=registry;this.serviceTypes=serviceTypes;this.auditoria=auditoria;this.telas=telas;}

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

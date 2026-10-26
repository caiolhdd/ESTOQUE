package br.com.estoque.adapter.in.web;

import br.com.estoque.application.port.in.*;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;

import static br.com.estoque.adapter.in.web.TelaViews.*;

/** JSON usado pelas telas (cadastro rápido de item e atualizações sem recarregar). */
@RestController
public class ApiController {
  private final CreateProductUseCase createProduct; private final GetDashboardUseCase dashboard; private final TelaViews telas;
  public ApiController(CreateProductUseCase createProduct,GetDashboardUseCase dashboard,TelaViews telas){this.createProduct=createProduct;this.dashboard=dashboard;this.telas=telas;}

  @PostMapping("/api/produtos") public ResponseEntity<?> createProductApi(@ModelAttribute EstoqueController.ProductForm form){
    try{return ResponseEntity.ok(view(createProduct.execute(form.command())));}
    catch(RuntimeException e){return ResponseEntity.badRequest().contentType(MediaType.TEXT_PLAIN).body(e.getMessage());}
  }
  @GetMapping("/api/produtos") public List<ProductView> products(){return dashboard.execute().products().stream().map(TelaViews::view).toList();}
  @GetMapping("/api/movimentos") public List<MovementView> movements(){var data=dashboard.execute();Map<Long,ProductView> byId=productsById(data.products());Map<Long,String> modelos=telas.nomesModelos();Map<Long,String> motivosNomes=telas.nomesMotivos();return data.movements().stream().limit(20).map(m->movementView(m,byId.get(m.productId()),modelos,motivosNomes)).toList();}
  @GetMapping("/api/atendimentos") public List<CallView> callsApi(){return telas.callViews(telas.produtos());}
}

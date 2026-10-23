package br.com.estoque;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.*;
import java.util.List;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Regra de dependência: domínio não conhece framework nem adaptadores; aplicação não conhece adaptadores. */
class ArchitectureTest {
  private static final Path ROOT=Path.of("src/main/java/br/com/estoque");

  @Test void domainIsFrameworkFree(){
    assertEquals(List.of(),violations("domain","import org.springframework","import jakarta.","import br.com.estoque.application","import br.com.estoque.adapter"));
  }
  @Test void applicationDependsOnlyOnAbstractions(){
    assertEquals(List.of(),violations("application","import jakarta.","import br.com.estoque.adapter"));
  }
  @Test void onlyCompositionRootUsesSpringInApplication(){
    assertEquals(List.of(),violations("application/service","import org.springframework"));
    assertEquals(List.of(),violations("application/port","import org.springframework"));
    assertEquals(List.of(),violations("application/inventory","import org.springframework"));
  }

  private static List<String> violations(String layer,String... forbidden){
    try(Stream<Path> files=Files.walk(ROOT.resolve(layer))){
      return files.filter(f->f.toString().endsWith(".java")).flatMap(f->{
        String src=read(f); return Stream.of(forbidden).filter(src::contains).map(x->ROOT.relativize(f)+" -> "+x);
      }).toList();
    }catch(IOException e){throw new UncheckedIOException(e);}
  }
  private static String read(Path f){try{return Files.readString(f);}catch(IOException e){throw new UncheckedIOException(e);}}
}

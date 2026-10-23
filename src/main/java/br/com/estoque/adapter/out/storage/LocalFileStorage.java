package br.com.estoque.adapter.out.storage;

import br.com.estoque.application.port.out.FileStoragePort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.UUID;

/** Arquivos numa pasta do servidor: pasta/ano/mês/uuid.ext. Nomes enviados pelo usuário nunca viram caminho. */
@Component
class LocalFileStorage implements FileStoragePort {
  private final Path root;

  LocalFileStorage(@Value("${estoque.arquivos.diretorio:./arquivos}") String directory){
    root=Path.of(directory).toAbsolutePath().normalize();
    try{Files.createDirectories(root);}catch(IOException e){throw new UncheckedIOException("Não foi possível criar a pasta de arquivos "+root,e);}
  }

  @Override public String save(String folder,String extension,byte[] content){
    if(!folder.matches("[a-z]+")||!extension.matches("[a-z0-9]+"))throw new IllegalArgumentException("Pasta ou extensão inválida.");
    LocalDate today=LocalDate.now();
    String key="%s/%d/%02d/%s.%s".formatted(folder,today.getYear(),today.getMonthValue(),UUID.randomUUID(),extension);
    Path target=resolve(key);
    try{
      Files.createDirectories(target.getParent());
      Path tmp=Files.createTempFile(target.getParent(),"upload-",".tmp");
      Files.write(tmp,content);
      Files.move(tmp,target,StandardCopyOption.ATOMIC_MOVE); // ninguém lê um arquivo pela metade
      return key;
    }catch(IOException e){throw new UncheckedIOException("Falha ao gravar arquivo",e);}
  }
  @Override public byte[] read(String key){
    try{return Files.readAllBytes(resolve(key));}
    catch(NoSuchFileException e){throw new IllegalArgumentException("Arquivo não encontrado.");}
    catch(IOException e){throw new UncheckedIOException(e);}
  }
  @Override public void delete(String key){
    try{Files.deleteIfExists(resolve(key));}catch(IOException e){throw new UncheckedIOException(e);}
  }
  private Path resolve(String key){
    Path p=root.resolve(key).normalize();
    if(!p.startsWith(root)||p.equals(root))throw new IllegalArgumentException("Caminho de arquivo inválido.");
    return p;
  }
}

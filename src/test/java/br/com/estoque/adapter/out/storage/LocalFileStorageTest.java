package br.com.estoque.adapter.out.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class LocalFileStorageTest {
  @TempDir Path dir;

  @Test void savesReadsAndDeletes(){
    LocalFileStorage storage=new LocalFileStorage(dir.toString());
    String key=storage.save("fotos","png",new byte[]{1,2,3});
    assertTrue(key.matches("fotos/\\d{4}/\\d{2}/[0-9a-f-]{36}\\.png"),key);
    assertArrayEquals(new byte[]{1,2,3},storage.read(key));
    storage.delete(key);
    assertThrows(IllegalArgumentException.class,()->storage.read(key));
  }
  @Test void keysCannotEscapeTheFolder() throws Exception{
    Path secret=Files.writeString(dir.resolve("segredo.txt"),"x");
    LocalFileStorage storage=new LocalFileStorage(dir.resolve("arquivos").toString());
    assertThrows(IllegalArgumentException.class,()->storage.read("../segredo.txt"));
    assertThrows(IllegalArgumentException.class,()->storage.delete("../segredo.txt"));
    assertThrows(IllegalArgumentException.class,()->storage.save("../x","png",new byte[]{1}));
    assertTrue(Files.exists(secret));
  }
}

package br.com.estoque.domain;

import br.com.estoque.domain.catalog.ItemKind;
import br.com.estoque.domain.catalog.Product;
import br.com.estoque.domain.media.ImageType;
import br.com.estoque.domain.media.Photo;
import br.com.estoque.domain.tracking.SerialUnit;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

class ModelRulesTest {
  @Test void averageCostIsWeightedAndKeptOnReturnsAndIssues(){
    Product p=Product.create("DJ","Disjuntor",null,"UN",BigDecimal.ZERO,ItemKind.PECA,false,null)
      .receive(new BigDecimal("10"),new BigDecimal("10")).receive(new BigDecimal("10"),new BigDecimal("20"));
    assertEquals(0,new BigDecimal("15").compareTo(p.averageCost()));
    p=p.issue(new BigDecimal("5")).receive(BigDecimal.ONE);
    assertEquals(0,new BigDecimal("15").compareTo(p.averageCost()));
    assertEquals(0,new BigDecimal("240").compareTo(p.stockValue()));
  }
  @Test void manufacturerNamesAreNormalizedForReuse(){
    assertEquals("CONTROL ID",new br.com.estoque.domain.catalog.Manufacturer(null,"  Control   iD ").name());
    assertThrows(IllegalArgumentException.class,()->new br.com.estoque.domain.catalog.Manufacturer(null," "));
  }
  @Test void serialUnitFollowsItsLifecycle(){
    SerialUnit u=SerialUnit.received(1L," sn-9 ",5L);
    assertEquals("SN-9",u.serialNumber());
    assertThrows(IllegalArgumentException.class,u::giveBack);
    SerialUnit out=u.checkOut(3L);
    assertEquals(SerialUnit.Status.COM_TECNICO,out.status());
    assertThrows(IllegalArgumentException.class,()->out.checkOut(4L));
    assertEquals(SerialUnit.Status.EM_ESTOQUE,out.giveBack().status());
    SerialUnit installed=out.install();
    assertEquals(3L,installed.serviceCallId());
    assertThrows(IllegalArgumentException.class,installed::giveBack);
  }
  @Test void imagesAreRecognizedByContentNotName(){
    assertEquals(Optional.of(ImageType.JPEG),ImageType.detect(new byte[]{(byte)0xFF,(byte)0xD8,(byte)0xFF,0}));
    assertEquals(Optional.of(ImageType.PNG),ImageType.detect(new byte[]{(byte)0x89,'P','N','G',0x0D,0x0A,0x1A,0x0A}));
    assertEquals(Optional.empty(),ImageType.detect("<svg onload=alert(1)>".getBytes()));
    var owner=new Photo.Owner(Photo.OwnerType.ITEM,1L);
    assertThrows(IllegalArgumentException.class,()->Photo.upload(owner,"k",ImageType.PNG,Photo.MAX_BYTES+1,"h",null,"Ana"));
  }
}

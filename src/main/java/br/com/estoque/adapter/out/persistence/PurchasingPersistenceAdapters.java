package br.com.estoque.adapter.out.persistence;

import br.com.estoque.adapter.out.persistence.PurchasingJpaEntities.*;
import br.com.estoque.application.port.out.*;
import br.com.estoque.domain.media.Photo;
import br.com.estoque.domain.purchasing.*;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import java.util.*;
import java.util.stream.Collectors;

/** Adaptadores JPA das portas de fornecedor, vínculos, recebimento, pendência e foto. */
final class PurchasingPersistenceAdapters {
  private PurchasingPersistenceAdapters(){}


  @Repository static class Suppliers implements SupplierRepositoryPort {
    private final SpringDataSupplierRepository rows; Suppliers(SpringDataSupplierRepository rows){this.rows=rows;}
    @Override public Supplier save(Supplier s){return toDomain(rows.save(new SupplierRow(s.id(),s.cnpj().value(),s.name(),s.phone(),s.email())));}
    @Override public Optional<Supplier> findById(Long id){return rows.findById(id).map(Suppliers::toDomain);}
    @Override public Optional<Supplier> findByCnpj(Cnpj cnpj){return rows.findByCnpj(cnpj.value()).map(Suppliers::toDomain);}
    @Override public List<Supplier> findAll(){return rows.findAll(Sort.by("name")).stream().map(Suppliers::toDomain).toList();}
    private static Supplier toDomain(SupplierRow r){return new Supplier(r.id,new Cnpj(r.cnpj),r.name,r.phone,r.email);}
  }

  @Repository static class SupplierItems implements SupplierItemRepositoryPort {
    private final SpringDataSupplierItemRepository rows; SupplierItems(SpringDataSupplierItemRepository rows){this.rows=rows;}
    @Override public Map<String,SupplierItem> findBySupplier(Long supplierId){
      return rows.findBySupplierId(supplierId).stream().collect(Collectors.toMap(r->r.supplierCode,r->new SupplierItem(r.id,r.supplierId,r.supplierCode,r.productId,r.supplierUnit,r.factor)));
    }
    @Override public void saveAll(List<SupplierItem> links){
      for(SupplierItem l:links){
        Long id=rows.findBySupplierIdAndSupplierCode(l.supplierId(),l.supplierCode()).map(r->r.id).orElse(null);
        rows.save(new SupplierItemRow(id,l.supplierId(),l.supplierCode(),l.productId(),l.supplierUnit(),l.factor()));
      }
    }
  }

  @Repository static class Receipts implements GoodsReceiptRepositoryPort {
    private final SpringDataReceiptRepository rows; Receipts(SpringDataReceiptRepository rows){this.rows=rows;}
    @Override public GoodsReceipt save(GoodsReceipt r){return rows.save(new ReceiptRow(r)).toDomain();}
    @Override public Optional<GoodsReceipt> findById(Long id){return rows.findById(id).map(ReceiptRow::toDomain);}
    @Override public List<GoodsReceipt> findAll(){return rows.findAll(Sort.by(Sort.Direction.DESC,"id")).stream().map(ReceiptRow::toDomain).toList();}
    @Override public boolean existsByAccessKey(String accessKey){return rows.existsByAccessKey(accessKey);}
  }

  @Repository static class Claims implements SupplierClaimRepositoryPort {
    private final SpringDataClaimRepository rows; Claims(SpringDataClaimRepository rows){this.rows=rows;}
    @Override public SupplierClaim save(SupplierClaim c){return rows.save(new ClaimRow(c)).toDomain();}
    @Override public Optional<SupplierClaim> findById(Long id){return rows.findById(id).map(ClaimRow::toDomain);}
    @Override public List<SupplierClaim> findAll(){return rows.findAll(Sort.by(Sort.Direction.DESC,"openedAt")).stream().map(ClaimRow::toDomain).toList();}
  }

  @Repository static class Photos implements PhotoRepositoryPort {
    private final SpringDataPhotoRepository rows; Photos(SpringDataPhotoRepository rows){this.rows=rows;}
    @Override public Photo save(Photo p){return rows.save(new PhotoRow(p)).toDomain();}
    @Override public Optional<Photo> findById(Long id){return rows.findById(id).map(PhotoRow::toDomain);}
    @Override public List<Photo> findByOwner(Photo.Owner o){return rows.findByOwnerTypeAndOwnerIdOrderByUploadedAtAsc(o.type(),o.id()).stream().map(PhotoRow::toDomain).toList();}
    @Override public Map<Long,Long> primaryPhotoIds(Photo.OwnerType type){return rows.findByOwnerTypeAndPrimaryTrue(type).stream().collect(Collectors.toMap(r->r.ownerId,r->r.id,(a,b)->a));}
    @Override public void delete(Long id){rows.deleteById(id);}
  }
}

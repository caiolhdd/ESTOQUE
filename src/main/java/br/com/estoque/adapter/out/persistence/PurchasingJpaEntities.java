package br.com.estoque.adapter.out.persistence;

import br.com.estoque.domain.media.ImageType;
import br.com.estoque.domain.media.Photo;
import br.com.estoque.domain.purchasing.GoodsReceipt;
import br.com.estoque.domain.purchasing.SupplierClaim;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Mapeamento das tabelas da V3. Campos de pacote: só os adaptadores deste pacote os leem. */
public final class PurchasingJpaEntities {
  private PurchasingJpaEntities(){}

  static String joinSerials(List<String> serials){return serials==null||serials.isEmpty()?null:String.join("\n",serials);}
  static List<String> splitSerials(String text){return text==null?List.of():Arrays.stream(text.split("\n")).filter(s->!s.isBlank()).toList();}

  @Entity @Table(name="fornecedor") public static class SupplierRow {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @Column(name="cnpj",nullable=false,unique=true) String cnpj; @Column(name="nome",nullable=false) String name;
    @Column(name="telefone") String phone; @Column(name="email") String email;
    protected SupplierRow(){}
    SupplierRow(Long id,String cnpj,String name,String phone,String email){this.id=id;this.cnpj=cnpj;this.name=name;this.phone=phone;this.email=email;}
  }

  @Entity @Table(name="fornecedor_item") public static class SupplierItemRow {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @Column(name="fornecedor_id",nullable=false) Long supplierId; @Column(name="codigo_fornecedor",nullable=false) String supplierCode;
    @Column(name="produto_id",nullable=false) Long productId; @Column(name="unidade_fornecedor") String supplierUnit; @Column(name="fator",nullable=false) BigDecimal factor;
    protected SupplierItemRow(){}
    SupplierItemRow(Long id,Long supplierId,String supplierCode,Long productId,String supplierUnit,BigDecimal factor){this.id=id;this.supplierId=supplierId;this.supplierCode=supplierCode;this.productId=productId;this.supplierUnit=supplierUnit;this.factor=factor;}
  }

  @Embeddable public static class LineRow {
    @Column(name="numero",nullable=false) int number; @Column(name="codigo_fornecedor",nullable=false) String supplierCode; @Column(name="descricao") String description;
    @Column(name="unidade_fornecedor") String supplierUnit; @Column(name="quantidade_nf",nullable=false) BigDecimal supplierQuantity; @Column(name="custo_unitario_nf",nullable=false) BigDecimal supplierUnitCost;
    @Column(name="produto_id") Long productId; @Column(name="fator") BigDecimal factor; @Column(name="series") String serials; @Column(name="pendencia_id") Long claimId;
    protected LineRow(){}
    LineRow(GoodsReceipt.Line l){number=l.number();supplierCode=l.supplierCode();description=l.description();supplierUnit=l.supplierUnit();supplierQuantity=l.supplierQuantity();supplierUnitCost=l.supplierUnitCost();productId=l.productId();factor=l.factor();serials=joinSerials(l.serials());claimId=l.claimId();}
  }
  @Embeddable public static class IssueRow {
    @Column(name="numero_linha",nullable=false) int lineNumber; @Enumerated(EnumType.STRING) @Column(name="tipo",nullable=false) SupplierClaim.Type type;
    @Column(name="quantidade",nullable=false) BigDecimal quantity; @Column(name="series") String serials; @Column(name="observacao") String note;
    protected IssueRow(){}
    IssueRow(int lineNumber,GoodsReceipt.Issue i){this.lineNumber=lineNumber;type=i.type();quantity=i.quantity();serials=joinSerials(i.serials());note=i.note();}
  }
  @Entity @Table(name="recebimento") public static class ReceiptRow {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @Column(name="fornecedor_id",nullable=false) Long supplierId; @Column(name="chave_acesso",nullable=false,unique=true) String accessKey;
    @Column(name="numero",nullable=false) String number; @Column(name="serie") String series; @Column(name="emitida_em") LocalDateTime issuedAt; @Column(name="xml_arquivo") String xmlStorageKey;
    @Enumerated(EnumType.STRING) @Column(name="situacao",nullable=false) GoodsReceipt.Status status; @Column(name="recebido_em") LocalDateTime receivedAt; @Column(name="recebido_por") String receivedBy;
    // Listas indexadas (@OrderColumn), não "bags": permite carregar as duas coleções juntas.
    @ElementCollection(fetch=FetchType.EAGER) @CollectionTable(name="recebimento_linha",joinColumns=@JoinColumn(name="recebimento_id")) @OrderColumn(name="ordem") List<LineRow> lines=new ArrayList<>();
    @ElementCollection(fetch=FetchType.EAGER) @CollectionTable(name="recebimento_excecao",joinColumns=@JoinColumn(name="recebimento_id")) @OrderColumn(name="ordem") List<IssueRow> issues=new ArrayList<>();
    protected ReceiptRow(){}
    ReceiptRow(GoodsReceipt r){
      id=r.id();supplierId=r.supplierId();accessKey=r.accessKey();number=r.number();series=r.series();issuedAt=r.issuedAt();xmlStorageKey=r.xmlStorageKey();status=r.status();receivedAt=r.receivedAt();receivedBy=r.receivedBy();
      r.lines().forEach(l->{lines.add(new LineRow(l));l.issues().forEach(i->issues.add(new IssueRow(l.number(),i)));});
    }
    GoodsReceipt toDomain(){
      List<GoodsReceipt.Line> domainLines=lines.stream().map(l->new GoodsReceipt.Line(l.number,l.supplierCode,l.description,l.supplierUnit,l.supplierQuantity,l.supplierUnitCost,l.productId,l.factor,splitSerials(l.serials),
        issues.stream().filter(i->i.lineNumber==l.number).map(i->new GoodsReceipt.Issue(i.type,i.quantity,splitSerials(i.serials),i.note)).toList(),l.claimId)).toList();
      return GoodsReceipt.restore(id,supplierId,accessKey,number,series,issuedAt,xmlStorageKey,status,receivedAt,receivedBy,domainLines);
    }
  }

  @Embeddable public static class ArrivalRow {
    @Column(name="recebimento_id") Long receiptId; @Column(name="quantidade",nullable=false) BigDecimal quantity; @Column(name="series") String serials;
    @Column(name="em",nullable=false) LocalDateTime at; @Column(name="por",nullable=false) String by;
    protected ArrivalRow(){}
    ArrivalRow(SupplierClaim.Arrival a){receiptId=a.receiptId();quantity=a.quantity();serials=joinSerials(a.serials());at=a.at();by=a.by();}
  }
  @Entity @Table(name="pendencia") public static class ClaimRow {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @Enumerated(EnumType.STRING) @Column(name="tipo",nullable=false) SupplierClaim.Type type;
    @Column(name="fornecedor_id",nullable=false) Long supplierId; @Column(name="produto_id",nullable=false) Long productId; @Column(name="recebimento_id") Long receiptId;
    @Column(name="quantidade",nullable=false) BigDecimal quantity; @Column(name="custo_unitario",nullable=false) BigDecimal unitCost; @Column(name="series") String serials;
    @Column(name="aberta_em",nullable=false) LocalDateTime openedAt; @Column(name="aberta_por",nullable=false) String openedBy; @Column(name="observacao") String note;
    @Enumerated(EnumType.STRING) @Column(name="situacao",nullable=false) SupplierClaim.Status status; @Enumerated(EnumType.STRING) @Column(name="resolucao") SupplierClaim.Resolution resolution;
    @Column(name="nota_encerramento") String closingNote;
    @ElementCollection(fetch=FetchType.EAGER) @CollectionTable(name="pendencia_chegada",joinColumns=@JoinColumn(name="pendencia_id")) @OrderColumn(name="ordem") List<ArrivalRow> arrivals=new ArrayList<>();
    protected ClaimRow(){}
    ClaimRow(SupplierClaim c){
      id=c.id();type=c.type();supplierId=c.supplierId();productId=c.productId();receiptId=c.receiptId();quantity=c.quantity();unitCost=c.unitCost();serials=joinSerials(c.serials());
      openedAt=c.openedAt();openedBy=c.openedBy();note=c.note();status=c.status();resolution=c.resolution();closingNote=c.closingNote();c.arrivals().forEach(a->arrivals.add(new ArrivalRow(a)));
    }
    SupplierClaim toDomain(){
      return SupplierClaim.restore(id,type,supplierId,productId,receiptId,quantity,unitCost,splitSerials(serials),openedAt,openedBy,note,status,resolution,closingNote,
        arrivals.stream().map(a->new SupplierClaim.Arrival(a.receiptId,a.quantity,splitSerials(a.serials),a.at,a.by)).toList());
    }
  }

  @Entity @Table(name="foto") public static class PhotoRow {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @Enumerated(EnumType.STRING) @Column(name="dono_tipo",nullable=false) Photo.OwnerType ownerType; @Column(name="dono_id",nullable=false) Long ownerId;
    @Column(name="arquivo",nullable=false,unique=true) String storageKey; @Enumerated(EnumType.STRING) @Column(name="tipo_imagem",nullable=false) ImageType type;
    @Column(name="tamanho_bytes",nullable=false) long sizeBytes; @Column(name="sha256",nullable=false) String sha256; @Column(name="legenda") String caption;
    @Column(name="enviada_em",nullable=false) LocalDateTime uploadedAt; @Column(name="enviada_por",nullable=false) String uploadedBy; @Column(name="principal",nullable=false) boolean primary;
    protected PhotoRow(){}
    PhotoRow(Photo p){id=p.id();ownerType=p.owner().type();ownerId=p.owner().id();storageKey=p.storageKey();type=p.type();sizeBytes=p.sizeBytes();sha256=p.sha256();caption=p.caption();uploadedAt=p.uploadedAt();uploadedBy=p.uploadedBy();primary=p.primary();}
    Photo toDomain(){return new Photo(id,new Photo.Owner(ownerType,ownerId),storageKey,type,sizeBytes,sha256,caption,uploadedAt,uploadedBy,primary);}
  }
}

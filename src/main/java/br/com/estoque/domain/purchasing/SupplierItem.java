package br.com.estoque.domain.purchasing;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Vínculo "código do produto no fornecedor → nosso item", aprendido no primeiro recebimento.
 * factor converte a unidade da NF para a unidade do estoque (1 CX = 10 UN → factor 10).
 */
public record SupplierItem(Long id,Long supplierId,String supplierCode,Long productId,String supplierUnit,BigDecimal factor){
  public SupplierItem{
    if(supplierId==null||productId==null)throw new IllegalArgumentException("Fornecedor e item são obrigatórios.");
    if(supplierCode==null||supplierCode.isBlank())throw new IllegalArgumentException("Código do fornecedor é obrigatório.");
    if(factor==null||factor.signum()<=0)throw new IllegalArgumentException("O fator de conversão deve ser maior que zero.");
    supplierCode=supplierCode.trim();
  }
  public static SupplierItem link(Long supplierId,String supplierCode,Long productId,String supplierUnit,BigDecimal factor){return new SupplierItem(null,supplierId,supplierCode,productId,supplierUnit,factor);}
  public BigDecimal toStockQuantity(BigDecimal supplierQuantity){return supplierQuantity.multiply(factor);}
  public BigDecimal toStockUnitCost(BigDecimal supplierUnitCost){return supplierUnitCost.divide(factor,6,RoundingMode.HALF_EVEN);}
}

package br.com.estoque.application.port.out;
import br.com.estoque.domain.purchasing.InvoiceData;
/** Lê o XML da NF-e. Conteúdo vem de fora: a implementação deve recusar DTD/entidades externas. Erros viram IllegalArgumentException. */
public interface InvoiceReaderPort { InvoiceData read(byte[] xml); }

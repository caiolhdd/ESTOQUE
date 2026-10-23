package br.com.estoque.application.port.out;
/** Guarda arquivos (fotos, XML) fora do banco. A chave devolvida é o único jeito de achar o arquivo de novo. */
public interface FileStoragePort { String save(String folder,String extension,byte[] content); byte[] read(String key); void delete(String key); }

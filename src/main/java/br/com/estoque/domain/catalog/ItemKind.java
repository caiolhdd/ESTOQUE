package br.com.estoque.domain.catalog;
/** Peças e equipamentos podem ser consumidos/instalados no cliente; ferramentas sempre voltam. */
public enum ItemKind { PECA, FERRAMENTA, EQUIPAMENTO; public boolean consumable(){return this!=FERRAMENTA;} }

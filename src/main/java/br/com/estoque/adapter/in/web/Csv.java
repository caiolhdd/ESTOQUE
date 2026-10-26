package br.com.estoque.adapter.in.web;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

/** Planilha CSV no formato que o Excel em português abre direto: ";" entre colunas, vírgula decimal e UTF-8 com BOM. */
final class Csv {
  private Csv(){}

  static ResponseEntity<byte[]> arquivo(String nome,List<String> cabecalho,List<List<Object>> linhas){
    StringBuilder sb=new StringBuilder("﻿").append(linha(List.copyOf(cabecalho)));
    linhas.forEach(l->sb.append(linha(l)));
    return ResponseEntity.ok().contentType(new MediaType("text","csv",StandardCharsets.UTF_8))
      .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(nome,StandardCharsets.UTF_8).build().toString())
      .body(sb.toString().getBytes(StandardCharsets.UTF_8));
  }
  static String linha(List<?> valores){return valores.stream().map(Csv::celula).collect(Collectors.joining(";"))+"\r\n";}
  static String celula(Object v){
    if(v==null)return "";
    String s=v instanceof BigDecimal b?b.stripTrailingZeros().toPlainString().replace('.',','):v.toString();
    // Texto que começa com = + - @ viraria fórmula no Excel: o apóstrofo o mantém como texto.
    if(!(v instanceof Number)&&!s.isEmpty()&&"=+-@".indexOf(s.charAt(0))>=0)s="'"+s;
    return s.contains(";")||s.contains("\"")||s.contains("\n")||s.contains("\r")?"\""+s.replace("\"","\"\"")+"\"":s;
  }
}

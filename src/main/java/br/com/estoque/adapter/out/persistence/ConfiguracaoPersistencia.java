package br.com.estoque.adapter.out.persistence;
import org.springframework.context.annotation.*;
@Configuration public class ConfiguracaoPersistencia { @Bean ServicoAuditoria servicoAuditoria(SpringDataAuditoriaRepository auditorias){return new ServicoAuditoria(auditorias);} }

package br.com.estoque.adapter.out.persistence;
import br.com.estoque.application.port.out.TransactionBoundary; import org.springframework.stereotype.Component; import org.springframework.transaction.PlatformTransactionManager; import org.springframework.transaction.support.TransactionTemplate; import java.util.function.Supplier;
@Component class SpringTransactionBoundary implements TransactionBoundary {
  private final TransactionTemplate transactions; SpringTransactionBoundary(PlatformTransactionManager manager){transactions=new TransactionTemplate(manager);}
  @Override public <T> T required(Supplier<T> work){return transactions.execute(status->work.get());}
}

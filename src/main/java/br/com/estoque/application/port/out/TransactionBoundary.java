package br.com.estoque.application.port.out;
import java.util.function.Supplier;
/** Transaction abstraction owned by the application; infrastructure supplies the implementation. */
public interface TransactionBoundary { <T> T required(Supplier<T> work); }

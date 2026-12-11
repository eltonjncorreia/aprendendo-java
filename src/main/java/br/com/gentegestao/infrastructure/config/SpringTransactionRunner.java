package br.com.gentegestao.infrastructure.config;

import br.com.gentegestao.application.port.out.TransactionRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/** {@link TransactionRunner} sobre o {@link TransactionTemplate} do Spring. */
@Component
public class SpringTransactionRunner implements TransactionRunner {

    private final TransactionTemplate transaction;

    /** @param transaction template de transação */
    public SpringTransactionRunner(TransactionTemplate transaction) {
        this.transaction = transaction;
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        return transaction.execute(status -> work.get());
    }
}

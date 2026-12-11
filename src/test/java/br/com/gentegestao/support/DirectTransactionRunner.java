package br.com.gentegestao.support;

import br.com.gentegestao.application.port.out.TransactionRunner;

import java.util.function.Supplier;

/** Fake para testes unitários de use case: executa o trabalho direto, sem transação. */
public final class DirectTransactionRunner implements TransactionRunner {

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        return work.get();
    }
}

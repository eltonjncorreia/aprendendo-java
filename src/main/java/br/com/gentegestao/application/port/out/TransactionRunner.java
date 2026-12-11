package br.com.gentegestao.application.port.out;

import java.util.function.Supplier;

/** Executa um trecho de use case dentro de uma transação, sem a aplicação depender de Spring. */
public interface TransactionRunner {

    /**
     * @param work trabalho com resultado
     * @param <T>  tipo do resultado
     * @return resultado do trabalho, após o commit
     */
    <T> T inTransaction(Supplier<T> work);

    /** @param work trabalho sem resultado */
    default void runInTransaction(Runnable work) {
        inTransaction(() -> {
            work.run();
            return null;
        });
    }
}

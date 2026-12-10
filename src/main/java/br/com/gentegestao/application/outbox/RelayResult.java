package br.com.gentegestao.application.outbox;

/**
 * Resultado de uma rodada do relay.
 *
 * @param fetched   eventos lidos do outbox
 * @param published eventos publicados com sucesso
 * @param failed    {@code true} se a rodada parou por erro de publicação
 */
public record RelayResult(int fetched, int published, boolean failed) {
}

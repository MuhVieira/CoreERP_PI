package coreerp.pagamento;

/**
 * O tipo de um pagamento, conforme o que ele faz com o saldo do pedido (RF06, RN11).
 *
 * <p>O banco grava o nome da constante na coluna {@code tipo_pagamento}, como no
 * {@code 03_dados.sql}.</p>
 */
public enum TipoPagamento {

    /** Parte do total, paga antes de o pedido ficar pronto. Não quita o pedido (RN02). */
    SINAL("Sinal"),

    /** O total do pedido, pago de uma vez, sem pagamento anterior. */
    INTEGRAL("Integral"),

    /** O que faltava do saldo, pago depois do sinal. Deixa o saldo em zero (RN04). */
    QUITACAO("Quitação");

    private final String nomeExibicao;

    TipoPagamento(String nomeExibicao) {
        this.nomeExibicao = nomeExibicao;
    }

    /**
     * Nome do tipo de pagamento para mostrar na tela.
     *
     * @return o nome em linguagem de loja, ex.: "Quitação"
     */
    public String getNomeExibicao() {
        return nomeExibicao;
    }
}

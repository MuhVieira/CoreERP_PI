package coreerp.pagamento;

/**
 * As formas de pagamento aceitas pela loja (RF06).
 *
 * <p>Os nomes são os mesmos do CHECK {@code ck_pagamento_forma} da tabela {@code pagamento}, porque
 * o banco grava o nome da constante. Cada forma tem uma taxa, que é descontada do valor pago.</p>
 */
public enum FormaPagamento {

    /** Dinheiro no caixa. */
    DINHEIRO("Dinheiro"),

    /** Pix. */
    PIX("Pix"),

    /** Cartão de crédito, na maquininha. */
    CARTAO_CREDITO("Cartão de crédito"),

    /** Cartão de débito, na maquininha. */
    CARTAO_DEBITO("Cartão de débito"),

    /** Boleto bancário. */
    BOLETO("Boleto");

    private final String nomeExibicao;

    FormaPagamento(String nomeExibicao) {
        this.nomeExibicao = nomeExibicao;
    }

    /**
     * Nome da forma de pagamento para mostrar na tela.
     *
     * @return o nome em linguagem de loja, ex.: "Cartão de crédito"
     */
    public String getNomeExibicao() {
        return nomeExibicao;
    }
}

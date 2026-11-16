package org.example.insumo.enums;

/**
 * Tipo de uma movimentação de estoque. É o valor gravado na coluna {@code tipo}
 * da tabela {@code movimentacao_estoque}. A quantidade gravada é sempre positiva;
 * é o tipo que diz se ela soma ou subtrai do estoque.
 */
public enum TipoMovimentacao {

    /** Compra de insumo de um fornecedor (soma). */
    ENTRADA_COMPRA(true),

    /** Correção manual para mais (soma). */
    AJUSTE_ENTRADA(true),

    /** Correção manual para menos (subtrai). */
    AJUSTE_SAIDA(false),

    /** Insumo perdido, estragado ou de pedido cancelado depois de produzido (subtrai). */
    PERDA(false),

    /** Consumo do insumo na produção de um pedido (subtrai). */
    SAIDA_PRODUCAO(false);

    private final boolean soma;

    TipoMovimentacao(boolean soma) {
        this.soma = soma;
    }

    /**
     * Informa se este tipo aumenta o estoque.
     *
     * @return {@code true} se soma no estoque, {@code false} se subtrai
     */
    public boolean somaNoEstoque() {
        return soma;
    }
}

package org.example.insumo.enums;

/**
 * Motivo de uma saída de insumo pedida pela parte de produtos (contrato do
 * {@code EstoqueInsumoService}). Cada motivo corresponde a um {@link TipoMovimentacao}.
 */
public enum MotivoMovimentacao {

    /** Consumo do insumo na produção de um pedido (RN03). */
    PRODUCAO(TipoMovimentacao.SAIDA_PRODUCAO),

    /** Insumo perdido, por exemplo num pedido cancelado depois de entrar em produção (RN08). */
    PERDA(TipoMovimentacao.PERDA);

    private final TipoMovimentacao tipo;

    MotivoMovimentacao(TipoMovimentacao tipo) {
        this.tipo = tipo;
    }

    /**
     * Retorna o tipo de movimentação gravado no banco para este motivo.
     *
     * @return o tipo de movimentação correspondente
     */
    public TipoMovimentacao getTipo() {
        return tipo;
    }

    /**
     * Converte um tipo de movimentação no motivo correspondente.
     *
     * @param tipo o tipo de movimentação
     * @return o motivo, ou {@code null} se o tipo não for uma saída de produção nem uma perda
     */
    public static MotivoMovimentacao de(TipoMovimentacao tipo) {
        for (MotivoMovimentacao motivo : values()) {
            if (motivo.tipo == tipo) {
                return motivo;
            }
        }
        return null;
    }
}

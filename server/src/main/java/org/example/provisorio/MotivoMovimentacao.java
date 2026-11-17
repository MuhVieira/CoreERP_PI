package org.example.provisorio;

/**
 * Motivo de uma saída de insumo do estoque (versão provisória).
 */
public enum MotivoMovimentacao {

    /** Consumo do insumo na produção de um pedido (RN03). */
    PRODUCAO,

    /** Insumo perdido, por exemplo num pedido cancelado depois de entrar em produção (RN08). */
    PERDA
}
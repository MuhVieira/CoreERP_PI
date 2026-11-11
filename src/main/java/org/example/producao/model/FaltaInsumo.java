package org.example.producao.model;

import java.math.BigDecimal;

/**
 * Um insumo que não tem estoque suficiente para produzir um pedido (UC19).
 *
 * @param idInsumo      o identificador do insumo
 * @param nomeInsumo    o nome do insumo, para mostrar no alerta
 * @param unidadeMedida a unidade de medida do insumo (ex.: "g", "un")
 * @param necessario    quanto o pedido precisa do insumo
 * @param disponivel    quanto existe em estoque
 */
public record FaltaInsumo(int idInsumo, String nomeInsumo, String unidadeMedida,
                          BigDecimal necessario, BigDecimal disponivel) {

    /**
     * Calcula quanto falta do insumo para produzir o pedido.
     *
     * @return a quantidade necessária menos a disponível
     */
    public BigDecimal faltante() {
        return necessario.subtract(disponivel);
    }
}

package coreerp.pedido;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Um insumo sem estoque suficiente para produzir o pedido, para o alerta da tela antes de
 * liberar o pedido para a cozinha (RN10).
 *
 * @param idInsumo      o identificador do insumo
 * @param insumo        o nome do insumo
 * @param unidadeMedida a unidade, ex.: "g" ou "un"
 * @param necessario    quanto o pedido precisa
 * @param disponivel    quanto existe em estoque
 */
public record FaltaInsumoDTO(int idInsumo, String insumo, String unidadeMedida, BigDecimal necessario,
                             BigDecimal disponivel) implements Serializable {

    /**
     * Calcula quanto falta do insumo.
     *
     * @return a quantidade necessária menos a disponível
     */
    public BigDecimal faltante() {
        return necessario.subtract(disponivel);
    }
}

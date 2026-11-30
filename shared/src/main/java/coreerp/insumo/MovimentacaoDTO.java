package coreerp.insumo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Uma movimentação do estoque como o histórico mostra. Nada é apagado: ajustes e perdas sempre
 * guardam o motivo e quem registrou.
 *
 * @param idMovimentacao o identificador no banco
 * @param dataHora       quando aconteceu
 * @param insumo         o nome do insumo
 * @param unidade        a unidade de medida
 * @param tipo           o tipo gravado no banco: {@code ENTRADA_COMPRA}, {@code AJUSTE_ENTRADA},
 *                       {@code AJUSTE_SAIDA}, {@code PERDA} ou {@code SAIDA_PRODUCAO}
 * @param quantidade     a quantidade, sempre positiva
 * @param idPedido       o pedido da baixa pela ficha, ou {@code null}
 * @param fornecedor     o fornecedor da compra, ou {@code null}
 * @param motivo         o motivo do ajuste ou da perda, ou {@code null}
 * @param quemRegistrou  o nome de quem registrou, ou {@code null} quando foi o sistema
 */
public record MovimentacaoDTO(int idMovimentacao, LocalDateTime dataHora, String insumo, String unidade, String tipo,
                              BigDecimal quantidade, Integer idPedido, String fornecedor, String motivo,
                              String quemRegistrou) implements Serializable {

    /**
     * Diz se a movimentação soma no estoque.
     *
     * @return {@code true} para as entradas de compra e os ajustes para mais
     */
    public boolean entrada() {
        return "ENTRADA_COMPRA".equals(tipo) || "AJUSTE_ENTRADA".equals(tipo);
    }
}

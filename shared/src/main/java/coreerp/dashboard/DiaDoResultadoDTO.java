package coreerp.dashboard;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * O resultado de um dia do período, para o gráfico do painel.
 *
 * @param dia         o dia
 * @param faturamento o que foi vendido no dia (itens e taxa de entrega)
 * @param lucroBruto  o faturamento do dia menos o custo dos insumos pela ficha técnica
 */
public record DiaDoResultadoDTO(LocalDate dia, BigDecimal faturamento, BigDecimal lucroBruto) implements Serializable {
}

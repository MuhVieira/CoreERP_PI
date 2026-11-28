package coreerp.parametro;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Os parâmetros que valem agora nas regras dos pedidos (M12, RN02), como a tela de parâmetros e
 * a tela do pedido mostram.
 *
 * <p>Uma grande encomenda é um pedido do tipo encomenda com total a partir de
 * {@code valorMinimoGrandeEncomenda}; ela só vai para a cozinha com {@code percentualSinal} do
 * total pago. Com o valor mínimo zero, toda encomenda pede sinal.</p>
 *
 * @param percentualSinal            o percentual mínimo de sinal, de 0 a 100 (ex.: {@code 50})
 * @param valorMinimoGrandeEncomenda o total a partir do qual a encomenda pede sinal
 */
public record ParametrosDoPedidoDTO(BigDecimal percentualSinal, BigDecimal valorMinimoGrandeEncomenda)
        implements Serializable {
}

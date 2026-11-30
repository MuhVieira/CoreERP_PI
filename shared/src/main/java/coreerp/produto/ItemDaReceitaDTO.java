package coreerp.produto;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Um insumo da ficha técnica como a tela manda ao servidor no cadastro ou na alteração do produto.
 *
 * @param idInsumo   o insumo
 * @param quantidade quanto uma unidade do produto usa, na unidade do insumo (ex.: {@code 300} g)
 */
public record ItemDaReceitaDTO(int idInsumo, BigDecimal quantidade) implements Serializable {
}

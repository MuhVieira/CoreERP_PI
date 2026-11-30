package coreerp.produto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * O produto como a tela manda ao servidor no cadastro ou na alteração (M03).
 *
 * @param nome          o nome do produto
 * @param precoUnitario o preço de venda de uma unidade
 * @param ficha         os insumos da ficha técnica; vazia se o produto ainda não tem ficha
 */
public record NovoProdutoDTO(String nome, BigDecimal precoUnitario, List<ItemDaReceitaDTO> ficha)
        implements Serializable {

    /** Guarda uma cópia da ficha, que nunca fica nula. */
    public NovoProdutoDTO {
        ficha = ficha == null ? List.of() : List.copyOf(ficha);
    }
}

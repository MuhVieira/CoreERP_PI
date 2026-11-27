package coreerp.pedido;

import java.io.Serializable;

/**
 * Um item de um pedido novo, como a tela de novo pedido monta.
 *
 * <p>O preço não vai junto: o servidor copia o preço do produto cadastrado no momento do
 * registro, para a estação não conseguir vender por outro valor.</p>
 *
 * @param idProduto  o identificador do produto
 * @param quantidade quantas unidades, maior que zero
 * @param observacao uma restrição ou um pedido especial do cliente para o item (RF10), ex.:
 *                   "sem coco", ou {@code null}
 */
public record NovoItemDTO(int idProduto, int quantidade, String observacao) implements Serializable {
}

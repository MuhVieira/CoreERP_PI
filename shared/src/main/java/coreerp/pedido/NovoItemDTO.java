package coreerp.pedido;

import java.io.Serializable;
import java.util.List;

/**
 * Um item de um pedido novo, como a tela de novo pedido monta.
 *
 * <p>O preço não vai junto: o servidor copia o preço do produto cadastrado no momento do
 * registro, para a estação não conseguir vender por outro valor.</p>
 *
 * <p>A personalização (RN07) vale para todas as unidades do item: os adicionais são os itens do
 * cardápio de adicionais e os removidos são insumos da ficha técnica do produto. O servidor busca a
 * porção e o preço de cada um.</p>
 *
 * @param idProduto  o identificador do produto
 * @param quantidade quantas unidades, maior que zero
 * @param observacao uma restrição ou um pedido especial do cliente para o item (RF10), ex.:
 *                   "sem coco", ou {@code null}
 * @param adicionais os identificadores dos adicionais do cardápio acrescentados ao item
 * @param removidos  os identificadores dos insumos da ficha técnica tirados do item
 */
public record NovoItemDTO(int idProduto, int quantidade, String observacao, List<Integer> adicionais,
                          List<Integer> removidos) implements Serializable {

    /**
     * Garante listas que não mudam depois, vazias quando não vierem.
     */
    public NovoItemDTO {
        adicionais = adicionais == null ? List.of() : List.copyOf(adicionais);
        removidos = removidos == null ? List.of() : List.copyOf(removidos);
    }

    /**
     * Item sem personalização.
     *
     * @param idProduto  o identificador do produto
     * @param quantidade quantas unidades, maior que zero
     * @param observacao uma restrição ou um pedido especial do cliente, ou {@code null}
     */
    public NovoItemDTO(int idProduto, int quantidade, String observacao) {
        this(idProduto, quantidade, observacao, List.of(), List.of());
    }
}

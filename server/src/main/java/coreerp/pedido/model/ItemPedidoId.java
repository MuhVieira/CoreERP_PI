package coreerp.pedido.model;

import java.io.Serializable;
import java.util.Objects;

/**
 * Chave do {@link ItemPedido} no banco: o pedido e o produto juntos, como a chave primária
 * {@code (id_pedido, id_produto)} do {@code item_pedido}. O JPA usa esta classe para achar o item
 * pela chave, por causa do {@code @IdClass}.
 */
public class ItemPedidoId implements Serializable {

    /** O identificador do pedido, com o mesmo nome do campo {@code pedido} do {@link ItemPedido}. */
    private int pedido;

    /** O identificador do produto do item. */
    private int idProduto;

    /**
     * Cria uma chave vazia. Quem chama é o JPA.
     */
    public ItemPedidoId() {
    }

    /**
     * Cria a chave de um item.
     *
     * @param pedido    o identificador do pedido
     * @param idProduto o identificador do produto
     */
    public ItemPedidoId(int pedido, int idProduto) {
        this.pedido = pedido;
        this.idProduto = idProduto;
    }

    /**
     * Compara duas chaves pelo pedido e pelo produto.
     *
     * @param outro o objeto a comparar
     * @return {@code true} se for a chave do mesmo item
     */
    @Override
    public boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof ItemPedidoId chave)) {
            return false;
        }
        return pedido == chave.pedido && idProduto == chave.idProduto;
    }

    /**
     * Calcula o código de espalhamento a partir do pedido e do produto.
     *
     * @return o código da chave
     */
    @Override
    public int hashCode() {
        return Objects.hash(pedido, idProduto);
    }
}

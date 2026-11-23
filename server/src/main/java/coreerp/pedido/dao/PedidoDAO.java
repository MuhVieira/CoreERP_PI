package coreerp.pedido.dao;
import coreerp.pedido.model.Pedido;
import java.util.List;

/**
 * Acesso aos pedidos gravados, sem depender de como eles são guardados.
 */
public interface PedidoDAO {
    /**
     * Grava um pedido novo.
     *
     * @param pedido o pedido a gravar
     */
    void salvar (Pedido pedido);

    /**
     * Grava as alterações de um pedido que já existe.
     *
     * @param pedido o pedido com os dados alterados
     */
    void atualizar (Pedido pedido);

    /**
     * Apaga um pedido.
     *
     * @param idPedido o identificador do pedido a apagar
     */
    void deletar (int idPedido);

    /**
     * Busca um pedido pelo identificador.
     *
     * @param idPedido o identificador do pedido
     * @return o pedido encontrado, ou {@code null} se não existir
     */
    Pedido buscarPorId (int idPedido);

    /**
     * Busca um pedido pelo tipo.
     *
     * @param tipoPedido o nome do tipo do pedido (ver {@link coreerp.pedido.enums.TipoPedido})
     * @return o pedido encontrado, ou {@code null} se não existir
     */
    Pedido buscarPorTipo (String tipoPedido);

    /**
     * Lista todos os pedidos gravados.
     *
     * @return os pedidos, ou uma lista vazia se não houver nenhum
     */
    List<Pedido> listarPedidos();
}
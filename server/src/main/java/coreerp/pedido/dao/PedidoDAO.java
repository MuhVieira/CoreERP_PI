package coreerp.pedido.dao;
import coreerp.pedido.enums.StatusPedido;
import coreerp.pedido.model.Pedido;
import coreerp.usuario.model.LogAuditoria;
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
     * Grava as alterações de um pedido junto com uma linha do log de auditoria (ex.: a exceção de
     * saldo, RN04 e CT10). As duas coisas são gravadas juntas ou nenhuma é gravada.
     *
     * @param pedido   o pedido com os dados alterados
     * @param registro a linha do log de auditoria
     */
    void atualizar (Pedido pedido, LogAuditoria registro);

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
     * Lista os pedidos que estão num status, na ordem em que foram registrados. É o que as
     * telas usam para montar as filas (por exemplo, a Cozinha com os pedidos em produção).
     *
     * @param status o status procurado
     * @return os pedidos nesse status, ou uma lista vazia se não houver nenhum
     */
    List<Pedido> listarPorStatus (StatusPedido status);

    /**
     * Lista todos os pedidos gravados.
     *
     * @return os pedidos, ou uma lista vazia se não houver nenhum
     */
    List<Pedido> listarPedidos();
}
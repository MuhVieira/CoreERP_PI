package coreerp.entrega.dao;

import coreerp.entrega.model.Entrega;

import java.util.List;

/**
 * Acesso às entregas gravadas (RF08).
 */
public interface EntregaDAO {

    /**
     * Grava uma entrega nova e preenche o identificador.
     *
     * @param entrega a entrega
     */
    void salvar(Entrega entrega);

    /**
     * Grava as mudanças de uma entrega que já existe.
     *
     * @param entrega a entrega
     */
    void atualizar(Entrega entrega);

    /**
     * Apaga uma entrega.
     *
     * @param idEntrega o identificador da entrega
     */
    void remover(int idEntrega);

    /**
     * Busca a entrega de um pedido.
     *
     * @param idPedido o identificador do pedido
     * @return a entrega, ou {@code null} se o pedido não tem entrega
     */
    Entrega buscarPorPedido(int idPedido);

    /**
     * Lista todas as entregas, pela ordem de gravação.
     *
     * @return as entregas, ou uma lista vazia
     */
    List<Entrega> listarTodas();
}

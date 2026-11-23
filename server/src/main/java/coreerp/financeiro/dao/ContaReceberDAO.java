package coreerp.financeiro.dao;

import coreerp.financeiro.model.ContaReceber;

import java.util.List;

/**
 * Operações de leitura e gravação das contas a receber.
 *
 * <p>Hoje a implementação é {@link ContaReceberEmMemoriaDAO}; quando o banco estiver
 * ligado no servidor, entra uma {@code ContaReceberHibernateDAO} e o service não muda.</p>
 */
public interface ContaReceberDAO {

    /**
     * Guarda uma conta nova e define o identificador dela.
     *
     * @param conta a conta a guardar
     */
    void salvar(ContaReceber conta);

    /**
     * Grava as mudanças de uma conta já guardada (recebimento, cancelamento).
     *
     * @param conta a conta com os dados novos
     */
    void atualizar(ContaReceber conta);

    /**
     * Busca uma conta pelo identificador.
     *
     * @param id o identificador
     * @return a conta, ou {@code null} se não existir
     */
    ContaReceber buscarPorId(long id);

    /**
     * Busca a conta gerada por um pedido.
     *
     * @param idPedido o número do pedido
     * @return a conta do pedido, ou {@code null} se o pedido ainda não gerou conta
     */
    ContaReceber buscarPorPedido(int idPedido);

    /**
     * Lista todas as contas guardadas.
     *
     * @return as contas, na ordem em que foram criadas
     */
    List<ContaReceber> listarTodas();
}

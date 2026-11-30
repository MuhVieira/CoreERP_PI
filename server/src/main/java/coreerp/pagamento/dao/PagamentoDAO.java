package coreerp.pagamento.dao;

import coreerp.pagamento.model.Pagamento;

import java.util.List;

/**
 * Acesso aos pagamentos gravados, sem depender de como eles são guardados.
 *
 * <p>Não há alterar nem excluir: um pagamento registrado não muda, porque o saldo do pedido e o
 * caixa dependem dele (RN04, RN11).</p>
 */
public interface PagamentoDAO {

    /**
     * Grava um pagamento novo. O identificador é definido ao gravar e fica no próprio pagamento.
     *
     * @param pagamento o pagamento a gravar
     */
    void salvar(Pagamento pagamento);

    /**
     * Lista os pagamentos de um pedido, do mais antigo para o mais novo.
     *
     * @param idPedido o identificador do pedido
     * @return os pagamentos do pedido, ou uma lista vazia se não houver nenhum
     */
    List<Pagamento> listarPorPedido(int idPedido);

    /**
     * Lista todos os pagamentos registrados, para o Financeiro (contas a receber e fluxo de caixa).
     *
     * @return os pagamentos, do mais antigo para o mais novo
     */
    List<Pagamento> listarTodos();
}

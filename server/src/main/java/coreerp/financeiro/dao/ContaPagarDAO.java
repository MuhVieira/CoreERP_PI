package coreerp.financeiro.dao;

import coreerp.financeiro.model.ContaPagar;
import coreerp.usuario.model.LogAuditoria;

import java.util.List;

/**
 * Operações de leitura e gravação das contas a pagar (tabela {@code despesa}).
 *
 * <p>Diz o que pode ser feito com as contas, sem dizer onde elas ficam: no servidor é a
 * {@link ContaPagarHibernateDAO}, e nos testes a {@link ContaPagarEmMemoriaDAO}. Toda gravação
 * leva junto o registro do log de auditoria (RF18), na mesma transação. Não existe "deletar":
 * conta errada é cancelada.</p>
 */
public interface ContaPagarDAO {

    /**
     * Guarda uma conta nova, define o identificador dela e grava o registro de auditoria.
     *
     * @param conta    a conta a guardar
     * @param registro quem lançou, o quê e quando
     */
    void salvar(ContaPagar conta, LogAuditoria registro);

    /**
     * Grava as mudanças de uma conta já guardada (pagamento, cancelamento) e o registro de auditoria.
     *
     * @param conta    a conta com os dados novos
     * @param registro quem mudou, o quê e quando
     */
    void atualizar(ContaPagar conta, LogAuditoria registro);

    /**
     * Busca uma conta pelo identificador.
     *
     * @param id o identificador
     * @return a conta, ou {@code null} se não existir
     */
    ContaPagar buscarPorId(long id);

    /**
     * Lista todas as contas guardadas.
     *
     * @return as contas, na ordem em que foram lançadas
     */
    List<ContaPagar> listarTodas();
}

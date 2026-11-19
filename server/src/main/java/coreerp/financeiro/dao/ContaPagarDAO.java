package coreerp.financeiro.dao;

import coreerp.financeiro.model.ContaPagar;

import java.util.List;

/**
 * Operações de leitura e gravação das contas a pagar.
 *
 * <p>Diz o que pode ser feito com as contas, sem dizer onde elas ficam. Hoje a
 * implementação é {@link ContaPagarEmMemoriaDAO}; quando o banco estiver ligado no
 * servidor, entra uma {@code ContaPagarHibernateDAO} e o service não muda.
 * Não existe "deletar": conta errada é cancelada.</p>
 */
public interface ContaPagarDAO {

    /**
     * Guarda uma conta nova e define o identificador dela.
     *
     * @param conta a conta a guardar
     */
    void salvar(ContaPagar conta);

    /**
     * Grava as mudanças de uma conta já guardada (pagamento, cancelamento).
     *
     * @param conta a conta com os dados novos
     */
    void atualizar(ContaPagar conta);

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

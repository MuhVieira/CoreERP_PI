package coreerp.financeiro.dao;

import coreerp.financeiro.model.ContaPagar;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Implementação de {@link ContaPagarDAO} que guarda as contas na memória do servidor, sem banco.
 *
 * <p><b>Provisória:</b> serve para o Financeiro funcionar pela rede antes de o banco estar
 * ligado. Os dados somem quando o servidor fecha. Os métodos são {@code synchronized}
 * porque as duas estações podem chamar o servidor ao mesmo tempo.</p>
 */
public class ContaPagarEmMemoriaDAO implements ContaPagarDAO {

    private final Map<Long, ContaPagar> contas = new LinkedHashMap<>();
    private long proximoId = 1;

    /** Cria o DAO vazio. */
    public ContaPagarEmMemoriaDAO() {
    }

    @Override
    public synchronized void salvar(ContaPagar conta) {
        conta.setId(proximoId);
        contas.put(proximoId, conta);
        proximoId++;
    }

    @Override
    public synchronized void atualizar(ContaPagar conta) {
        contas.put(conta.getId(), conta);
    }

    @Override
    public synchronized ContaPagar buscarPorId(long id) {
        return contas.get(id);
    }

    @Override
    public synchronized List<ContaPagar> listarTodas() {
        return new ArrayList<>(contas.values());
    }
}

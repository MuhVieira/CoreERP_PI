package coreerp.financeiro.dao;

import coreerp.financeiro.model.ContaReceber;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Implementação de {@link ContaReceberDAO} que guarda as contas na memória do servidor, sem banco.
 *
 * <p><b>Provisória:</b> serve para o Financeiro funcionar pela rede antes de o banco estar
 * ligado. Os dados somem quando o servidor fecha. Os métodos são {@code synchronized}
 * porque as duas estações podem chamar o servidor ao mesmo tempo.</p>
 */
public class ContaReceberEmMemoriaDAO implements ContaReceberDAO {

    private final Map<Long, ContaReceber> contas = new LinkedHashMap<>();
    private long proximoId = 1;

    /** Cria o DAO vazio. */
    public ContaReceberEmMemoriaDAO() {
    }

    @Override
    public synchronized void salvar(ContaReceber conta) {
        conta.setId(proximoId);
        contas.put(proximoId, conta);
        proximoId++;
    }

    @Override
    public synchronized void atualizar(ContaReceber conta) {
        contas.put(conta.getId(), conta);
    }

    @Override
    public synchronized ContaReceber buscarPorId(long id) {
        return contas.get(id);
    }

    @Override
    public synchronized ContaReceber buscarPorPedido(int idPedido) {
        for (ContaReceber conta : contas.values()) {
            if (conta.getIdPedido() != null && conta.getIdPedido() == idPedido) {
                return conta;
            }
        }
        return null;
    }

    @Override
    public synchronized List<ContaReceber> listarTodas() {
        return new ArrayList<>(contas.values());
    }
}

package coreerp.financeiro.dao;

import coreerp.financeiro.model.ContaPagar;
import coreerp.usuario.model.LogAuditoria;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Implementação de {@link ContaPagarDAO} que guarda as contas na memória, para os testes.
 *
 * <p>Os registros de auditoria ficam numa lista, para o teste conferir o que foi registrado. Os
 * métodos são {@code synchronized} porque as duas estações podem chamar o servidor ao mesmo
 * tempo.</p>
 */
public class ContaPagarEmMemoriaDAO implements ContaPagarDAO {

    private final Map<Long, ContaPagar> contas = new LinkedHashMap<>();
    private final List<LogAuditoria> registros = new ArrayList<>();
    private long proximoId = 1;

    /** Cria o DAO vazio. */
    public ContaPagarEmMemoriaDAO() {
    }

    @Override
    public synchronized void salvar(ContaPagar conta, LogAuditoria registro) {
        conta.setId(proximoId);
        contas.put(proximoId, conta);
        proximoId++;
        registros.add(registro);
    }

    @Override
    public synchronized void atualizar(ContaPagar conta, LogAuditoria registro) {
        contas.put(conta.getId(), conta);
        registros.add(registro);
    }

    @Override
    public synchronized ContaPagar buscarPorId(long id) {
        return contas.get(id);
    }

    @Override
    public synchronized List<ContaPagar> listarTodas() {
        return new ArrayList<>(contas.values());
    }

    /**
     * Devolve os registros de auditoria gravados junto com as contas.
     *
     * @return os registros, na ordem em que foram gravados
     */
    public synchronized List<LogAuditoria> registros() {
        return new ArrayList<>(registros);
    }
}

package coreerp.fornecedor.dao;

import coreerp.fornecedor.model.Fornecedor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Implementação de {@link FornecedorDAO} que guarda os fornecedores na memória, sem banco de dados.
 *
 * Serve para testar as regras de fornecedores sem depender do banco.
 * Os dados somem quando o programa fecha.
 */
public class FornecedorEmMemoriaDAO implements FornecedorDAO {

    private final Map<Integer, Fornecedor> fornecedores = new LinkedHashMap<>();
    private int proximoId = 1;

    /**
     * Cria o DAO vazio.
     */
    public FornecedorEmMemoriaDAO() {
    }

    @Override
    public void salvar(Fornecedor fornecedor) {
        fornecedor.setIdFornecedor(proximoId);
        fornecedores.put(proximoId, fornecedor);
        proximoId++;
    }

    @Override
    public void atualizar(Fornecedor fornecedor) {
        if (!fornecedores.containsKey(fornecedor.getIdFornecedor())) {
            throw new IllegalArgumentException("Fornecedor com ID " + fornecedor.getIdFornecedor() + " não foi encontrado.");
        }
        fornecedores.put(fornecedor.getIdFornecedor(), fornecedor);
    }

    @Override
    public void deletar(int idFornecedor) {
        fornecedores.remove(idFornecedor);
    }

    @Override
    public Fornecedor buscarPorId(int idFornecedor) {
        return fornecedores.get(idFornecedor);
    }

    @Override
    public Fornecedor buscarPorDocumento(String cpfCnpj) {
        for (Fornecedor fornecedor : fornecedores.values()) {
            if (fornecedor.getCpfCnpj().equals(cpfCnpj)) {
                return fornecedor;
            }
        }
        return null;
    }

    @Override
    public List<Fornecedor> listarTodos() {
        return new ArrayList<>(fornecedores.values());
    }
}

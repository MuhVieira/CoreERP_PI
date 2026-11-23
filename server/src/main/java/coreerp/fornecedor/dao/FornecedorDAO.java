package coreerp.fornecedor.dao;

import coreerp.fornecedor.model.Fornecedor;

import java.util.List;

public interface FornecedorDAO {
    void salvar(Fornecedor fornecedor);
    void atualizar(Fornecedor fornecedor);
    void deletar(int IdFornecedor);
    Fornecedor buscarPorId(int idFornecedor);
    Fornecedor buscarPorDocumento(String cpfCnpj);
    List<Fornecedor> listarTodos();
}
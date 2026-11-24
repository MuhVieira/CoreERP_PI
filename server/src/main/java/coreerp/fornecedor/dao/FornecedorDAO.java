package coreerp.fornecedor.dao;

import coreerp.fornecedor.model.Fornecedor;

import java.util.List;

/**
 * Operações de leitura e gravação de fornecedores.
 *
 * Esta interface diz o que pode ser feito com os fornecedores guardados,
 * sem dizer onde eles ficam. Cada implementação decide: em memória
 * ({@link FornecedorEmMemoriaDAO}) ou no banco de dados ({@link FornecedorHibernateDAO}).
 */
public interface FornecedorDAO {

    /**
     * Guarda um fornecedor novo, com os telefones, e define o identificador dele.
     *
     * @param fornecedor o fornecedor a guardar
     */
    void salvar(Fornecedor fornecedor);

    /**
     * Substitui os dados de um fornecedor já guardado, pelo identificador.
     *
     * @param fornecedor o fornecedor com os dados novos
     * @throws IllegalArgumentException se não existir fornecedor com esse identificador
     */
    void atualizar(Fornecedor fornecedor);

    /**
     * Apaga um fornecedor e os telefones dele. Se ele não existir, nada acontece.
     *
     * @param idFornecedor o identificador do fornecedor a apagar
     */
    void deletar(int idFornecedor);

    /**
     * Busca um fornecedor pelo identificador.
     *
     * @param idFornecedor o identificador do fornecedor
     * @return o fornecedor encontrado, ou {@code null} se não existir
     */
    Fornecedor buscarPorId(int idFornecedor);

    /**
     * Busca um fornecedor pelo CPF ou CNPJ, só com os dígitos.
     *
     * @param cpfCnpj o documento do fornecedor
     * @return o fornecedor encontrado, ou {@code null} se não existir
     */
    Fornecedor buscarPorDocumento(String cpfCnpj);

    /**
     * Lista todos os fornecedores guardados.
     *
     * @return os fornecedores, na ordem em que foram cadastrados
     */
    List<Fornecedor> listarTodos();
}

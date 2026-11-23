package coreerp.produto.dao;

import coreerp.produto.model.Produto;

import java.util.List;

/**
 * Operações de leitura e gravação de produtos.
 *
 * Esta interface diz o que pode ser feito com os produtos guardados,
 * sem dizer onde eles ficam. Cada implementação decide: em memória
 * ({@link ProdutoEmMemoriaDAO}) ou no banco de dados ({@link ProdutoHibernateDAO}).
 */
public interface ProdutoDAO {

    /**
     * Guarda um produto novo e define o identificador dele.
     *
     * @param produto o produto a guardar
     */
    void salvar(Produto produto);

    /**
     * Substitui os dados de um produto já guardado, pelo identificador.
     *
     * @param produto o produto com os dados novos
     * @throws IllegalArgumentException se não existir produto com esse identificador
     */
    void atualizar(Produto produto);

    /**
     * Apaga um produto. Se ele não existir, nada acontece.
     *
     * @param idProduto o identificador do produto a apagar
     */
    void deletar(int idProduto);

    /**
     * Busca um produto pelo identificador.
     *
     * @param idProduto o identificador do produto
     * @return o produto encontrado, ou {@code null} se não existir
     */
    Produto buscarPorId(int idProduto);

    /**
     * Busca um produto pelo nome, sem caseSensitive.
     *
     * @param nome o nome do produto
     * @return o produto encontrado, ou {@code null} se não existir
     */
    Produto buscarPorNome(String nome);

    /**
     * Lista todos os produtos guardados.
     *
     * @return os produtos, na ordem em que foram cadastrados
     */
    List<Produto> listarTodos();
}
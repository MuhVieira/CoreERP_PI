package org.example.produto.service;

import org.example.produto.dao.ProdutoDAO;
import org.example.produto.model.ItemReceita;
import org.example.produto.model.Produto;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Regras de negócio do cadastro de produtos e das fichas técnicas
 * (UC15 Gerenciar fichas técnicas, UC16 Calcular custo do produto e
 * UC17 Gerenciar produtos e preços).
 *
 * Toda alteração de produto passa por aqui antes de chegar ao {@link ProdutoDAO}.
 * Dados inválidos geram {@link IllegalArgumentException}; conflito com outro
 * produto já cadastrado gera {@link IllegalStateException}. As mensagens são
 * escritas para serem mostradas ao usuário.
 */
public class ProdutoService {

    private final ProdutoDAO produtoDAO;

    /**
     * Cria o service usando o DAO informado para guardar e buscar os produtos.
     *
     * @param produtoDAO o DAO de produtos (em memória ou no banco)
     */
    public ProdutoService(ProdutoDAO produtoDAO) {
        this.produtoDAO = produtoDAO;
    }

    /**
     * Cadastra um produto novo, depois de validar os dados e a ficha técnica.
     *
     * @param produto o produto a cadastrar
     * @throws IllegalArgumentException se o nome, o preço ou a ficha técnica forem inválidos
     * @throws IllegalStateException    se já existir um produto com o mesmo nome
     */
    public void salvar(Produto produto) {
        validar(produto);
        if (produtoDAO.buscarPorNome(produto.getNome()) != null) {
            throw new IllegalStateException("Já existe um produto cadastrado com o nome \"" + produto.getNome().trim() + "\".");
        }
        produtoDAO.salvar(produto);
    }

    /**
     * Atualiza um produto já cadastrado, depois de validar os dados e a ficha técnica.
     *
     * @param produto o produto com os dados novos
     * @throws IllegalArgumentException se o produto não existir ou se os dados forem inválidos
     * @throws IllegalStateException    se o novo nome já for usado por outro produto
     */
    public void atualizar(Produto produto) {
        validar(produto);
        if (produtoDAO.buscarPorId(produto.getIdProduto()) == null) {
            throw new IllegalArgumentException("Produto com ID " + produto.getIdProduto() + " não foi encontrado.");
        }
        Produto mesmoNome = produtoDAO.buscarPorNome(produto.getNome());
        if (mesmoNome != null && mesmoNome.getIdProduto() != produto.getIdProduto()) {
            throw new IllegalStateException("Já existe outro produto com o nome \"" + produto.getNome().trim() + "\".");
        }
        produtoDAO.atualizar(produto);
    }

    /**
     * Exclui um produto cadastrado.
     *
     * @param idProduto o identificador do produto
     * @throws IllegalArgumentException se o produto não existir
     */
    public void deletar(int idProduto) {
        if (produtoDAO.buscarPorId(idProduto) == null) {
            throw new IllegalArgumentException("Produto com ID " + idProduto + " não foi encontrado.");
        }
        produtoDAO.deletar(idProduto);
    }

    /**
     * Busca um produto pelo identificador.
     *
     * @param idProduto o identificador do produto
     * @return o produto encontrado, ou {@code null} se não existir
     */
    public Produto buscarPorId(int idProduto) {
        return produtoDAO.buscarPorId(idProduto);
    }

    /**
     * Lista todos os produtos cadastrados.
     *
     * @return os produtos, na ordem em que foram cadastrados
     */
    public List<Produto> listarTodos() {
        return produtoDAO.listarTodos();
    }

    /**
     * Calcula o custo de uma unidade do produto pela ficha técnica (UC16).
     *
     * @param idProduto o identificador do produto
     * @return o custo de uma unidade do produto
     * @throws IllegalArgumentException se o produto não existir
     */
    public BigDecimal calcularCusto(int idProduto) {
        Produto produto = produtoDAO.buscarPorId(idProduto);
        if (produto == null) {
            throw new IllegalArgumentException("Produto com ID " + idProduto + " não foi encontrado.");
        }
        return produto.calcularCusto();
    }

    /**
     * Confere os dados obrigatórios do produto e a ficha técnica.
     *
     * @param produto o produto a conferir
     * @throws IllegalArgumentException na primeira regra que não for cumprida
     */
    private void validar(Produto produto) {
        if (produto == null) {
            throw new IllegalArgumentException("O produto não foi informado.");
        }
        if (produto.getNome() == null || produto.getNome().trim().isEmpty()) {
            throw new IllegalArgumentException("O nome do produto não pode estar vazio.");
        }
        if (produto.getPrecoUnitario() == null || produto.getPrecoUnitario().signum() <= 0) {
            throw new IllegalArgumentException("O preço do produto deve ser maior que zero.");
        }
        validarFichaTecnica(produto);
    }

    /**
     * Confere cada item da ficha técnica: insumo informado, quantidade maior
     * que zero e nenhum insumo repetido.
     *
     * @param produto o produto cuja ficha técnica será conferida
     * @throws IllegalArgumentException no primeiro item inválido
     */
    private void validarFichaTecnica(Produto produto) {
        Set<Integer> insumosJaUsados = new HashSet<>();
        for (ItemReceita item : produto.getItensReceita()) {
            if (item.getInsumo() == null) {
                throw new IllegalArgumentException("Todo item da ficha técnica precisa de um insumo.");
            }
            String nomeInsumo = item.getInsumo().getNome();
            if (item.getQuantidadeUtilizada() == null || item.getQuantidadeUtilizada().signum() <= 0) {
                throw new IllegalArgumentException("A quantidade de \"" + nomeInsumo + "\" na ficha técnica deve ser maior que zero.");
            }
            if (!insumosJaUsados.add(item.getInsumo().getIdInsumo())) {
                throw new IllegalArgumentException("O insumo \"" + nomeInsumo + "\" aparece mais de uma vez na ficha técnica.");
            }
        }
    }
}
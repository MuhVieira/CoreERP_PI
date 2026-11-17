package org.example.produto.dao;

import org.example.produto.model.Produto;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Implementação de {@link ProdutoDAO} que guarda os produtos na memória, sem banco de dados.
 *
 * Serve para desenvolver e testar as regras de produtos antes de o banco estar
 * pronto. Os dados somem quando o programa fecha.
 */
public class ProdutoEmMemoriaDAO implements ProdutoDAO {

    private final Map<Integer, Produto> produtos = new LinkedHashMap<>();
    private int proximoId = 1;

    /**
     * Cria o DAO vazio.
     */
    public ProdutoEmMemoriaDAO() {
    }

    @Override
    public void salvar(Produto produto) {
        produto.setIdProduto(proximoId);
        produtos.put(proximoId, produto);
        proximoId++;
    }

    @Override
    public void atualizar(Produto produto) {
        if (!produtos.containsKey(produto.getIdProduto())) {
            throw new IllegalArgumentException("Produto com ID " + produto.getIdProduto() + " não foi encontrado.");
        }
        produtos.put(produto.getIdProduto(), produto);
    }

    @Override
    public void deletar(int idProduto) {
        produtos.remove(idProduto);
    }

    @Override
    public Produto buscarPorId(int idProduto) {
        return produtos.get(idProduto);
    }

    @Override
    public Produto buscarPorNome(String nome) {
        for (Produto produto : produtos.values()) {
            if (produto.getNome().equalsIgnoreCase(nome.trim())) {
                return produto;
            }
        }
        return null;
    }

    @Override
    public List<Produto> listarTodos() {
        return new ArrayList<>(produtos.values());
    }
}
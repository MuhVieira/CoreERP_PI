package org.example.produto.model;

import java.math.BigDecimal;

/**
 * Produto vendido pela loja (ex.: bolo, brigadeiro, torta), com o preço de venda.
 *
 * Corresponde à tabela {@code Produto} do modelo lógico do banco. A ficha
 * técnica (insumos usados para fazer o produto) vai ser ligada a essa classe
 */
public class Produto {

    private int idProduto;
    private String nome;
    private BigDecimal precoUnitario;

    /**
     * Construtor vazio, exigido por bibliotecas que montam o objeto sozinhas.
     */
    public Produto() {
    }

    /**
     * Cria um produto com todos os dados.
     *
     * @param idProduto     identificador do produto
     * @param nome          nome do produto (ex.: "Bolo de chocolate")
     * @param precoUnitario preço de venda de uma unidade do produto
     */
    public Produto(int idProduto, String nome, BigDecimal precoUnitario) {
        this.idProduto = idProduto;
        this.nome = nome;
        this.precoUnitario = precoUnitario;
    }

    /**
     * Retorna o identificador do produto.
     *
     * @return o identificador do produto
     */
    public int getIdProduto() {
        return idProduto;
    }

    /**
     * Altera o identificador do produto.
     *
     * @param idProduto o novo identificador do produto
     */
    public void setIdProduto(int idProduto) {
        this.idProduto = idProduto;
    }

    /**
     * Retorna o nome do produto.
     *
     * @return o nome do produto
     */
    public String getNome() {
        return nome;
    }

    /**
     * Altera o nome do produto.
     *
     * @param nome o novo nome do produto
     */
    public void setNome(String nome) {
        this.nome = nome;
    }

    /**
     * Retorna o preço de venda de uma unidade do produto.
     *
     * @return o preço de venda de uma unidade
     */
    public BigDecimal getPrecoUnitario() {
        return precoUnitario;
    }

    /**
     * Altera o preço de venda de uma unidade do produto.
     *
     * @param precoUnitario o novo preço de venda de uma unidade
     */
    public void setPrecoUnitario(BigDecimal precoUnitario) {
        this.precoUnitario = precoUnitario;
    }

    @Override
    public String toString() {
        return "Produto{idProduto=" + idProduto + ", nome='" + nome + "', precoUnitario=" + precoUnitario + '}';
    }
}
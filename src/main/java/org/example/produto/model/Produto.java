package org.example.produto.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Produto vendido pela loja (ex.: bolo, brigadeiro, torta), com o preço de venda
 * e a ficha técnica (os insumos usados para fazer uma unidade do produto).
 *
 * Corresponde à tabela {@code Produto} do modelo lógico do banco. Os itens
 * da ficha técnica correspondem à tabela {@code Receita_Contem}.
 */
public class Produto {

    private int idProduto;
    private String nome;
    private BigDecimal precoUnitario;
    private final List<ItemReceita> itensReceita = new ArrayList<>();

    /**
     * Construtor vazio, exigido por bibliotecas que montam o objeto sozinhas.
     */
    public Produto() {
    }

    /**
     * Cria um produto com todos os dados, ainda sem ficha técnica.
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
     * Adiciona um item à ficha técnica do produto.
     *
     * @param item o insumo e a quantidade usada em uma unidade do produto
     */
    public void adicionarItemReceita(ItemReceita item) {
        itensReceita.add(item);
    }

    /**
     * Remove um item da ficha técnica do produto.
     *
     * @param item o item a remover
     */
    public void removerItemReceita(ItemReceita item) {
        itensReceita.remove(item);
    }

    /**
     * Retorna os itens da ficha técnica, somente para leitura.
     * Para alterar a ficha técnica, use {@link #adicionarItemReceita(ItemReceita)}
     * e {@link #removerItemReceita(ItemReceita)}.
     *
     * @return a lista de itens da ficha técnica, que não pode ser modificada
     */
    public List<ItemReceita> getItensReceita() {
        return Collections.unmodifiableList(itensReceita);
    }

    /**
     * Calcula o custo de uma unidade do produto: a soma do custo de todos os
     * itens da ficha técnica (UC16).
     *
     * @return o custo de uma unidade do produto, ou zero se a ficha técnica estiver vazia
     */
    public BigDecimal calcularCusto() {
        BigDecimal total = BigDecimal.ZERO;
        for (ItemReceita item : itensReceita) {
            total = total.add(item.calcularCusto());
        }
        return total;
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
        return "Produto{idProduto=" + idProduto + ", nome='" + nome + "', precoUnitario=" + precoUnitario
                + ", itensReceita=" + itensReceita.size() + '}';
    }
}
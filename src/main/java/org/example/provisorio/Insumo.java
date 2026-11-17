package org.example.provisorio;

import java.math.BigDecimal;

/**
 * Versão provisória do insumo (matéria-prima ou embalagem), usada pela parte
 * de produtos e fichas técnicas enquanto a classe definitiva não fica pronta.
 *
 * Tem só os campos que a parte de produtos precisa, com os nomes da tabela
 * {@code Insumo} do modelo lógico do banco. Quando o {@code Insumo} definitivo
 * for entregue, esta classe deve ser apagada e os imports trocados.
 */
public class Insumo {

    private int idInsumo;
    private String nome;
    private String unidadeMedida;
    private BigDecimal quantidadeEstoque;
    private BigDecimal custoUnitario;

    /**
     * Construtor vazio, exigido por bibliotecas que montam o objeto sozinhas.
     */
    public Insumo() {
    }

    /**
     * Cria um insumo com todos os dados.
     *
     * @param idInsumo          identificador do insumo
     * @param nome              nome do insumo (ex.: "Farinha de trigo")
     * @param unidadeMedida     unidade em que o estoque é contado (ex.: "g", "ml", "un")
     * @param quantidadeEstoque quantidade disponível, na unidade de medida
     * @param custoUnitario     custo de uma unidade de medida (ex.: preço de 1 g)
     */
    public Insumo(int idInsumo, String nome, String unidadeMedida,
                  BigDecimal quantidadeEstoque, BigDecimal custoUnitario) {
        this.idInsumo = idInsumo;
        this.nome = nome;
        this.unidadeMedida = unidadeMedida;
        this.quantidadeEstoque = quantidadeEstoque;
        this.custoUnitario = custoUnitario;
    }

    /**
     * Retorna o identificador do insumo.
     *
     * @return o identificador do insumo
     */
    public int getIdInsumo() {
        return idInsumo;
    }

    /**
     * Altera o identificador do insumo.
     *
     * @param idInsumo o novo identificador do insumo
     */
    public void setIdInsumo(int idInsumo) {
        this.idInsumo = idInsumo;
    }

    /**
     * Retorna o nome do insumo.
     *
     * @return o nome do insumo
     */
    public String getNome() {
        return nome;
    }

    /**
     * Altera o nome do insumo.
     *
     * @param nome o novo nome do insumo
     */
    public void setNome(String nome) {
        this.nome = nome;
    }

    /**
     * Retorna a unidade de medida do estoque.
     *
     * @return a unidade de medida do estoque
     */
    public String getUnidadeMedida() {
        return unidadeMedida;
    }

    /**
     * Altera a unidade de medida.
     *
     * @param unidadeMedida a nova unidade de medida
     */
    public void setUnidadeMedida(String unidadeMedida) {
        this.unidadeMedida = unidadeMedida;
    }

    /**
     * Retorna a quantidade disponível em estoque.
     *
     * @return a quantidade disponível em estoque
     */
    public BigDecimal getQuantidadeEstoque() {
        return quantidadeEstoque;
    }

    /**
     * Altera a quantidade em estoque.
     *
     * @param quantidadeEstoque a nova quantidade em estoque
     */
    public void setQuantidadeEstoque(BigDecimal quantidadeEstoque) {
        this.quantidadeEstoque = quantidadeEstoque;
    }

    /**
     * Retorna o custo de uma unidade de medida.
     *
     * @return o custo de uma unidade de medida
     */
    public BigDecimal getCustoUnitario() {
        return custoUnitario;
    }

    /**
     * Altera o custo de uma unidade de medida.
     *
     * @param custoUnitario o novo custo de uma unidade de medida
     */
    public void setCustoUnitario(BigDecimal custoUnitario) {
        this.custoUnitario = custoUnitario;
    }

    @Override
    public String toString() {
        return "Insumo{idInsumo=" + idInsumo + ", nome='" + nome + "', unidadeMedida='" + unidadeMedida
                + "', quantidadeEstoque=" + quantidadeEstoque + ", custoUnitario=" + custoUnitario + '}';
    }
}
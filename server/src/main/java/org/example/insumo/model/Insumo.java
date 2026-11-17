package org.example.insumo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Insumo (matéria-prima ou embalagem) da confeitaria. Mapeia a tabela {@code insumo}.
 *
 * Quantidades e custos usam {@link BigDecimal}. A unidade de medida é a mesma da
 * ficha técnica (por exemplo "g", "ml", "un"). O estoque pode ficar negativo (RN10).
 */
@Entity
@Table(name = "insumo")
public class Insumo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_insumo")
    private int idInsumo;

    @Column(name = "nome", nullable = false, length = 120)
    private String nome;

    @Column(name = "unidade_medida", nullable = false, length = 20)
    private String unidadeMedida;

    @Column(name = "quantidade_estoque", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidadeEstoque = BigDecimal.ZERO;

    @Column(name = "estoque_minimo", nullable = false, precision = 12, scale = 3)
    private BigDecimal estoqueMinimo = BigDecimal.ZERO;

    @Column(name = "custo_unitario", nullable = false, precision = 12, scale = 4)
    private BigDecimal custoUnitario;

    @Column(name = "data_validade")
    private LocalDate dataValidade;

    /**
     * Construtor vazio, exigido pelo Hibernate.
     */
    public Insumo() {
    }

    /**
     * Cria um insumo novo, ainda sem estoque.
     *
     * @param nome          nome do insumo (ex.: "Farinha de trigo")
     * @param unidadeMedida unidade em que o estoque é contado (ex.: "g", "ml", "un")
     * @param estoqueMinimo quantidade mínima desejada em estoque
     * @param custoUnitario custo de uma unidade de medida (ex.: preço de 1 g)
     */
    public Insumo(String nome, String unidadeMedida, BigDecimal estoqueMinimo, BigDecimal custoUnitario) {
        this.nome = nome;
        this.unidadeMedida = unidadeMedida;
        this.estoqueMinimo = estoqueMinimo;
        this.custoUnitario = custoUnitario;
    }

    /**
     * Informa se o estoque atual está abaixo do estoque mínimo.
     *
     * @return {@code true} se a quantidade em estoque é menor que o mínimo
     */
    public boolean estaAbaixoDoMinimo() {
        return quantidadeEstoque.compareTo(estoqueMinimo) < 0;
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
     * @param idInsumo o novo identificador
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
     * @param nome o novo nome
     */
    public void setNome(String nome) {
        this.nome = nome;
    }

    /**
     * Retorna a unidade de medida do estoque.
     *
     * @return a unidade de medida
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
     * @return a quantidade em estoque
     */
    public BigDecimal getQuantidadeEstoque() {
        return quantidadeEstoque;
    }

    /**
     * Altera a quantidade em estoque. Só o serviço de estoque deve chamar este método.
     *
     * @param quantidadeEstoque a nova quantidade
     */
    public void setQuantidadeEstoque(BigDecimal quantidadeEstoque) {
        this.quantidadeEstoque = quantidadeEstoque;
    }

    /**
     * Retorna o estoque mínimo desejado.
     *
     * @return o estoque mínimo
     */
    public BigDecimal getEstoqueMinimo() {
        return estoqueMinimo;
    }

    /**
     * Altera o estoque mínimo.
     *
     * @param estoqueMinimo o novo estoque mínimo
     */
    public void setEstoqueMinimo(BigDecimal estoqueMinimo) {
        this.estoqueMinimo = estoqueMinimo;
    }

    /**
     * Retorna o custo de uma unidade de medida.
     *
     * @return o custo unitário
     */
    public BigDecimal getCustoUnitario() {
        return custoUnitario;
    }

    /**
     * Altera o custo de uma unidade de medida.
     *
     * @param custoUnitario o novo custo unitário
     */
    public void setCustoUnitario(BigDecimal custoUnitario) {
        this.custoUnitario = custoUnitario;
    }

    /**
     * Retorna a data de validade, quando houver.
     *
     * @return a data de validade, ou {@code null}
     */
    public LocalDate getDataValidade() {
        return dataValidade;
    }

    /**
     * Altera a data de validade.
     *
     * @param dataValidade a nova data de validade, ou {@code null}
     */
    public void setDataValidade(LocalDate dataValidade) {
        this.dataValidade = dataValidade;
    }

    @Override
    public String toString() {
        return "Insumo{idInsumo=" + idInsumo + ", nome='" + nome + "', unidadeMedida='" + unidadeMedida
                + "', quantidadeEstoque=" + quantidadeEstoque + ", estoqueMinimo=" + estoqueMinimo
                + ", custoUnitario=" + custoUnitario + '}';
    }
}

package org.example.insumo.model;

import org.example.insumo.enums.MotivoMovimentacao;
import org.example.insumo.enums.TipoMovimentacao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Registro de uma entrada, saída, ajuste ou perda de insumo. Mapeia a tabela
 * {@code movimentacao_estoque}.
 *
 * A quantidade é sempre positiva; o {@link TipoMovimentacao} diz se soma ou subtrai.
 * Fornecedor, pedido e funcionário ficam como identificadores simples, porque as
 * entidades deles são de outros módulos; o banco garante as chaves estrangeiras.
 */
@Entity
@Table(name = "movimentacao_estoque")
public class MovimentacaoEstoque {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_movimentacao")
    private int idMovimentacao;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_insumo", nullable = false)
    private Insumo insumo;

    @Column(name = "id_fornecedor")
    private Integer idFornecedor;

    @Column(name = "id_pedido")
    private Integer idPedido;

    @Column(name = "id_funcionario")
    private Integer idFuncionario;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 20)
    private TipoMovimentacao tipo;

    @Column(name = "quantidade", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidade;

    @Column(name = "custo_unitario", precision = 12, scale = 4)
    private BigDecimal custoUnitario;

    @Column(name = "motivo", length = 200)
    private String motivo;

    @Column(name = "data_hora", nullable = false)
    private LocalDateTime dataHora;

    /**
     * Construtor vazio, exigido pelo Hibernate.
     */
    public MovimentacaoEstoque() {
    }

    /** Preenche a data e hora se ninguém preencheu antes de gravar. */
    @PrePersist
    void preencherDataHora() {
        if (dataHora == null) {
            dataHora = LocalDateTime.now();
        }
    }

    /**
     * Retorna o identificador do insumo movimentado.
     *
     * @return o identificador do insumo
     */
    public int getIdInsumo() {
        return insumo.getIdInsumo();
    }

    /**
     * Retorna o motivo no formato do contrato da parte de produtos.
     *
     * @return {@link MotivoMovimentacao#PRODUCAO} ou {@link MotivoMovimentacao#PERDA},
     *         ou {@code null} se for outro tipo de movimentação
     */
    public MotivoMovimentacao getMotivoMovimentacao() {
        return MotivoMovimentacao.de(tipo);
    }

    /**
     * Retorna o identificador da movimentação.
     *
     * @return o identificador da movimentação
     */
    public int getIdMovimentacao() {
        return idMovimentacao;
    }

    /**
     * Retorna o insumo movimentado.
     *
     * @return o insumo
     */
    public Insumo getInsumo() {
        return insumo;
    }

    /**
     * Altera o insumo movimentado.
     *
     * @param insumo o insumo
     */
    public void setInsumo(Insumo insumo) {
        this.insumo = insumo;
    }

    /**
     * Retorna o fornecedor da compra, quando houver.
     *
     * @return o identificador do fornecedor, ou {@code null}
     */
    public Integer getIdFornecedor() {
        return idFornecedor;
    }

    /**
     * Altera o fornecedor da compra.
     *
     * @param idFornecedor o identificador do fornecedor, ou {@code null}
     */
    public void setIdFornecedor(Integer idFornecedor) {
        this.idFornecedor = idFornecedor;
    }

    /**
     * Retorna o pedido que causou a saída, quando houver.
     *
     * @return o identificador do pedido, ou {@code null}
     */
    public Integer getIdPedido() {
        return idPedido;
    }

    /**
     * Altera o pedido que causou a saída.
     *
     * @param idPedido o identificador do pedido, ou {@code null}
     */
    public void setIdPedido(Integer idPedido) {
        this.idPedido = idPedido;
    }

    /**
     * Retorna quem registrou a movimentação (auditoria, RF18).
     *
     * @return o identificador do funcionário, ou {@code null}
     */
    public Integer getIdFuncionario() {
        return idFuncionario;
    }

    /**
     * Altera quem registrou a movimentação.
     *
     * @param idFuncionario o identificador do funcionário, ou {@code null}
     */
    public void setIdFuncionario(Integer idFuncionario) {
        this.idFuncionario = idFuncionario;
    }

    /**
     * Retorna o tipo da movimentação.
     *
     * @return o tipo
     */
    public TipoMovimentacao getTipo() {
        return tipo;
    }

    /**
     * Altera o tipo da movimentação.
     *
     * @param tipo o novo tipo
     */
    public void setTipo(TipoMovimentacao tipo) {
        this.tipo = tipo;
    }

    /**
     * Retorna a quantidade movimentada (sempre positiva).
     *
     * @return a quantidade
     */
    public BigDecimal getQuantidade() {
        return quantidade;
    }

    /**
     * Altera a quantidade movimentada.
     *
     * @param quantidade a nova quantidade, maior que zero
     */
    public void setQuantidade(BigDecimal quantidade) {
        this.quantidade = quantidade;
    }

    /**
     * Retorna o custo pago por unidade, nas entradas de compra.
     *
     * @return o custo unitário, ou {@code null}
     */
    public BigDecimal getCustoUnitario() {
        return custoUnitario;
    }

    /**
     * Altera o custo pago por unidade.
     *
     * @param custoUnitario o custo unitário, ou {@code null}
     */
    public void setCustoUnitario(BigDecimal custoUnitario) {
        this.custoUnitario = custoUnitario;
    }

    /**
     * Retorna a descrição livre do motivo (ex.: "caiu no chão").
     *
     * @return o texto do motivo, ou {@code null}
     */
    public String getMotivo() {
        return motivo;
    }

    /**
     * Altera a descrição livre do motivo.
     *
     * @param motivo o texto do motivo, ou {@code null}
     */
    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    /**
     * Retorna quando a movimentação foi registrada.
     *
     * @return a data e hora
     */
    public LocalDateTime getDataHora() {
        return dataHora;
    }

    /**
     * Altera a data e hora da movimentação.
     *
     * @param dataHora a data e hora
     */
    public void setDataHora(LocalDateTime dataHora) {
        this.dataHora = dataHora;
    }

    @Override
    public String toString() {
        return "MovimentacaoEstoque{idMovimentacao=" + idMovimentacao + ", tipo=" + tipo
                + ", quantidade=" + quantidade + ", idPedido=" + idPedido + ", dataHora=" + dataHora + '}';
    }
}

package coreerp.pagamento.model;

import coreerp.comum.RegraDeNegocioException;
import coreerp.pagamento.FormaPagamento;
import coreerp.pagamento.TipoPagamento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Um pagamento recebido de um pedido (M06, RF06, RN11).
 *
 * <p>O pagamento acontece fora do sistema (no caixa, na maquininha ou no banco), e o operador
 * registra o que recebeu: valor, forma, tipo, data e hora. A taxa da forma de pagamento é
 * descontada na hora do registro, e o pagamento guarda a taxa em reais e o valor líquido, que é o
 * que entra para a loja. O saldo devedor do pedido usa o valor pago, sem descontar a taxa (RN04).</p>
 *
 * <p>Depois de criado, o valor, a forma, o tipo, a taxa e a data não mudam: o único setter é o do
 * identificador, que o DAO em memória usa ao gravar. No banco, é a linha da tabela
 * {@code pagamento}. O pedido é guardado só pelo identificador ({@code id_pedido}), porque quem
 * confere se o pedido existe é o service, e o pagamento não precisa carregar o pedido inteiro.</p>
 */
@Entity
@Table(name = "pagamento")
public class Pagamento {

    private static final BigDecimal CEM = new BigDecimal("100");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pagamento")
    private int idPagamento;

    @Column(name = "id_pedido", nullable = false)
    private int idPedido;

    @Column(name = "valor_pago", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorPago;

    @Enumerated(EnumType.STRING)
    @Column(name = "forma_pagamento", nullable = false, length = 20)
    private FormaPagamento formaPagamento;

    @Column(name = "taxa_aplicada", nullable = false, precision = 12, scale = 2)
    private BigDecimal taxaAplicada;

    @Column(name = "valor_liquido", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorLiquido;

    @Column(name = "data_hora_pagamento", nullable = false)
    private LocalDateTime dataHoraPagamento;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_pagamento", nullable = false, length = 30)
    private TipoPagamento tipoPagamento;

    /**
     * Construtor usado pelo Hibernate ao ler um pagamento do banco.
     */
    protected Pagamento() {
    }

    /**
     * Cria o pagamento e calcula a taxa e o valor líquido.
     *
     * <p>A taxa é o valor pago vezes o percentual da forma de pagamento, com 2 casas e
     * arredondamento para cima a partir da metade (ex.: 1% de R$ 419,50 dá R$ 4,20). O valor
     * líquido é o valor pago menos a taxa.</p>
     *
     * @param idPedido       o identificador do pedido pago
     * @param valorPago      o valor recebido do cliente, maior que zero e com até 2 casas
     * @param formaPagamento a forma de pagamento
     * @param tipoPagamento  o tipo do pagamento (sinal, integral ou quitação)
     * @param percentualTaxa o percentual da taxa da forma de pagamento, de 0 a 100 (ex.: {@code 3.5})
     * @param dataHora       a data e a hora em que o pagamento foi recebido
     * @throws RegraDeNegocioException se o valor for vazio, zero, negativo ou tiver mais de 2 casas,
     *         se a forma, o tipo ou a data e hora faltarem, ou se o percentual estiver fora de 0 a 100
     */
    public Pagamento(int idPedido, BigDecimal valorPago, FormaPagamento formaPagamento,
                     TipoPagamento tipoPagamento, BigDecimal percentualTaxa, LocalDateTime dataHora) {
        if (valorPago == null || valorPago.signum() <= 0) {
            throw new RegraDeNegocioException("Informe um valor pago maior que zero.");
        }
        if (valorPago.stripTrailingZeros().scale() > 2) {
            throw new RegraDeNegocioException("O valor pago deve ter no máximo 2 casas depois da vírgula.");
        }
        if (formaPagamento == null) {
            throw new RegraDeNegocioException("Informe a forma de pagamento.");
        }
        if (tipoPagamento == null) {
            throw new RegraDeNegocioException("Informe o tipo do pagamento (sinal, integral ou quitação).");
        }
        if (percentualTaxa == null || percentualTaxa.signum() < 0 || percentualTaxa.compareTo(CEM) > 0) {
            throw new RegraDeNegocioException("A taxa da forma de pagamento deve ficar entre 0% e 100%.");
        }
        if (dataHora == null) {
            throw new RegraDeNegocioException("Informe a data e a hora do pagamento.");
        }
        this.idPedido = idPedido;
        this.valorPago = valorPago.setScale(2, RoundingMode.UNNECESSARY);
        this.formaPagamento = formaPagamento;
        this.tipoPagamento = tipoPagamento;
        this.taxaAplicada = this.valorPago.multiply(percentualTaxa)
                .divide(CEM, 2, RoundingMode.HALF_UP);
        this.valorLiquido = this.valorPago.subtract(taxaAplicada);
        this.dataHoraPagamento = dataHora;
    }

    /**
     * Devolve o identificador do pagamento, definido pelo banco ao gravar.
     *
     * @return o identificador, ou {@code 0} se o pagamento ainda não foi gravado
     */
    public int getIdPagamento() {
        return idPagamento;
    }

    /**
     * Define o identificador do pagamento. Só o DAO usa, ao gravar sem banco.
     *
     * @param idPagamento o identificador
     */
    public void setIdPagamento(int idPagamento) {
        this.idPagamento = idPagamento;
    }

    /**
     * Devolve o identificador do pedido pago.
     *
     * @return o identificador do pedido
     */
    public int getIdPedido() {
        return idPedido;
    }

    /**
     * Devolve o valor recebido do cliente, antes da taxa.
     *
     * @return o valor pago, com 2 casas
     */
    public BigDecimal getValorPago() {
        return valorPago;
    }

    /**
     * Devolve a forma de pagamento.
     *
     * @return a forma de pagamento
     */
    public FormaPagamento getFormaPagamento() {
        return formaPagamento;
    }

    /**
     * Devolve a taxa da forma de pagamento, em reais.
     *
     * @return a taxa, com 2 casas; {@code 0.00} no dinheiro e no Pix, com as taxas padrão
     */
    public BigDecimal getTaxaAplicada() {
        return taxaAplicada;
    }

    /**
     * Devolve o que entra para a loja: o valor pago menos a taxa.
     *
     * @return o valor líquido, com 2 casas
     */
    public BigDecimal getValorLiquido() {
        return valorLiquido;
    }

    /**
     * Devolve a data e a hora em que o pagamento foi recebido.
     *
     * @return a data e a hora do pagamento
     */
    public LocalDateTime getDataHoraPagamento() {
        return dataHoraPagamento;
    }

    /**
     * Devolve o tipo do pagamento.
     *
     * @return o tipo (sinal, integral ou quitação)
     */
    public TipoPagamento getTipoPagamento() {
        return tipoPagamento;
    }
}

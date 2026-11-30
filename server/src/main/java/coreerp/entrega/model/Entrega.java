package coreerp.entrega.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A entrega de um pedido (RF08), na tabela {@code entrega}.
 *
 * <p>Cada pedido tem no máximo uma entrega ({@code uq_entrega_pedido}). A entrega pode ser
 * combinada antes, sem a data e hora de saída, e completada quando o pedido sai. O pedido é
 * guardado só pelo identificador, para o módulo de entregas não depender do mapeamento do
 * pedido.</p>
 */
@Entity
@Table(name = "entrega")
public class Entrega {

    /** O tamanho máximo do nome do entregador ({@code VARCHAR(120)}). */
    public static final int TAMANHO_DO_ENTREGADOR = 120;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_entrega")
    private int idEntrega;

    @Column(name = "id_pedido", nullable = false, unique = true)
    private int idPedido;

    @Column(name = "entregador", nullable = false, length = TAMANHO_DO_ENTREGADOR)
    private String entregador;

    @Column(name = "custo_entrega", nullable = false, precision = 12, scale = 2)
    private BigDecimal custoEntrega;

    @Column(name = "taxa_cobrada_cliente", nullable = false, precision = 12, scale = 2)
    private BigDecimal taxaCobradaCliente;

    @Column(name = "data_hora_saida")
    private LocalDateTime dataHoraSaida;

    /** Construtor exigido pelo Hibernate. */
    protected Entrega() {
    }

    /**
     * Cria a entrega de um pedido, ainda sem a saída.
     *
     * @param idPedido           o pedido entregue
     * @param entregador         quem leva o pedido
     * @param custoEntrega       o custo do deslocamento para a loja
     * @param taxaCobradaCliente a taxa de entrega cobrada do cliente
     */
    public Entrega(int idPedido, String entregador, BigDecimal custoEntrega, BigDecimal taxaCobradaCliente) {
        this.idPedido = idPedido;
        this.entregador = entregador;
        this.custoEntrega = custoEntrega;
        this.taxaCobradaCliente = taxaCobradaCliente;
    }

    /**
     * Registra a saída do pedido, com quem levou e os valores combinados na hora.
     *
     * @param entregador         quem leva o pedido
     * @param custoEntrega       o custo do deslocamento para a loja
     * @param taxaCobradaCliente a taxa de entrega cobrada do cliente
     * @param quando             a data e hora da saída
     */
    public void registrarSaida(String entregador, BigDecimal custoEntrega, BigDecimal taxaCobradaCliente,
                               LocalDateTime quando) {
        this.entregador = entregador;
        this.custoEntrega = custoEntrega;
        this.taxaCobradaCliente = taxaCobradaCliente;
        this.dataHoraSaida = quando;
    }

    /**
     * Diz se o pedido já saiu para entrega.
     *
     * @return {@code true} se a data e hora de saída já foram registradas
     */
    public boolean saiu() {
        return dataHoraSaida != null;
    }

    /**
     * Retorna o identificador da entrega.
     *
     * @return o identificador, ou {@code 0} antes de gravar
     */
    public int getIdEntrega() {
        return idEntrega;
    }

    /**
     * Define o identificador da entrega (usado pelo DAO em memória).
     *
     * @param idEntrega o identificador
     */
    public void setIdEntrega(int idEntrega) {
        this.idEntrega = idEntrega;
    }

    /**
     * Retorna o pedido entregue.
     *
     * @return o identificador do pedido
     */
    public int getIdPedido() {
        return idPedido;
    }

    /**
     * Retorna quem leva o pedido.
     *
     * @return o nome do entregador
     */
    public String getEntregador() {
        return entregador;
    }

    /**
     * Retorna o custo do deslocamento para a loja.
     *
     * @return o custo, com 2 casas
     */
    public BigDecimal getCustoEntrega() {
        return custoEntrega;
    }

    /**
     * Retorna a taxa de entrega cobrada do cliente.
     *
     * @return a taxa, com 2 casas
     */
    public BigDecimal getTaxaCobradaCliente() {
        return taxaCobradaCliente;
    }

    /**
     * Retorna quando o pedido saiu.
     *
     * @return a data e hora da saída, ou {@code null} se ainda não saiu
     */
    public LocalDateTime getDataHoraSaida() {
        return dataHoraSaida;
    }
}

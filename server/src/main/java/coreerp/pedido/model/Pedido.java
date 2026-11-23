package coreerp.pedido.model;
import jakarta.persistence.*;
import coreerp.comum.RegraDeNegocioException;
import coreerp.pedido.enums.FormaEntrega;
import coreerp.pedido.enums.StatusPedido;
import coreerp.pedido.enums.TipoPedido;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pedido de um cliente da confeitaria (M05).
 *
 * <p>Todo pedido começa em {@link StatusPedido#AGUARDANDO_PAGAMENTO}. Não existe
 * {@code setStatus}: o status só muda por {@link #avancarPara(StatusPedido)} e
 * {@link #cancelar()}, que conferem se a mudança é permitida.</p>
 *
 * <p>Os itens só mudam enquanto o pedido está em {@link StatusPedido#AGUARDANDO_PAGAMENTO}:
 * na entrada em produção o estoque é baixado (RN03), e depois disso o caminho para mudar o
 * pedido é cancelá-lo, com o registro de perda (RN08), e registrar um novo.</p>
 */
@Entity
@Table(name = "pedidos")

public class Pedido {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pedido")
    private int idPedido;

    @Column(name = "cliente")
    private int idCliente;

    @Column(name = "data_hora_pedido", nullable = false)
    private LocalDateTime dataHoraPedido;

    @Enumerated (EnumType.STRING)
    @Column(name = "tipo_pedido", nullable = false)
    private TipoPedido tipoPedido;

    @Enumerated (EnumType.STRING)
    @Column(name = "forma_entrega", nullable = false)
    private FormaEntrega formaEntrega;

    @Column(name = "endereco")
    private String endereco;

    @Enumerated (EnumType.STRING)
    @Column(name = "status_pedido", nullable = false)
    private StatusPedido statusPedido = StatusPedido.AGUARDANDO_PAGAMENTO;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ItemPedido> itens = new ArrayList<>();

    @Column(name = "observacoes")
    private String observacoes;

//---------------------------------------------------------------------------------------------------------------------------------------------------

    /**
     * Cria um pedido vazio, em {@link StatusPedido#AGUARDANDO_PAGAMENTO}. Também é usado pelo
     * JPA para montar o pedido lido do banco.
     */
    public Pedido() {}

//---------------------------------------------------------------------------------------------------------------------------------------------------

    /**
     * Acrescenta um item ao pedido e liga o item a este pedido.
     *
     * @param item o item a acrescentar
     * @throws RegraDeNegocioException se o item for nulo ou se o pedido já saiu de
     *         {@link StatusPedido#AGUARDANDO_PAGAMENTO}
     */
    public void adicionarItem(ItemPedido item) {
        garantirQueOsItensPodemMudar();
        if (item == null) {
            throw new RegraDeNegocioException("O item do pedido não pode ser vazio.");
        }
        item.setPedido(this);
        itens.add(item);
    }

    /**
     * Tira um item do pedido e desliga o item deste pedido.
     *
     * @param item o item a tirar
     * @throws RegraDeNegocioException se o item não for deste pedido ou se o pedido já saiu de
     *         {@link StatusPedido#AGUARDANDO_PAGAMENTO}
     */
    public void removerItem(ItemPedido item) {
        garantirQueOsItensPodemMudar();
        if (!itens.remove(item)) {
            throw new RegraDeNegocioException("O item informado não faz parte deste pedido.");
        }
        item.setPedido(null);
    }

    /**
     * Devolve os itens do pedido. Para mudar os itens, use {@link #adicionarItem(ItemPedido)} e
     * {@link #removerItem(ItemPedido)}.
     *
     * @return a lista de itens, que não pode ser alterada
     */
    public List<ItemPedido> getItens() {
        return Collections.unmodifiableList(itens);
    }

    /**
     * Calcula o valor do pedido: a soma dos subtotais dos itens, já com as personalizações
     * (ver {@link ItemPedido#calcularSubtotal()}).
     *
     * @return o total, com 2 casas decimais; {@code 0.00} se o pedido não tiver itens
     */
    public BigDecimal calcularTotal() {
        BigDecimal total = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (ItemPedido item : itens) {
            total = total.add(item.calcularSubtotal());
        }
        return total;
    }

    private void garantirQueOsItensPodemMudar() {
        if (statusPedido != StatusPedido.AGUARDANDO_PAGAMENTO) {
            throw new RegraDeNegocioException(
                    "Os itens só podem ser alterados antes da produção. Este pedido está " + statusPedido
                            + ": cancele o pedido e registre um novo.");
        }
    }

//---------------------------------------------------------------------------------------------------------------------------------------------------

    /**
     * Devolve o identificador do pedido.
     *
     * @return o identificador, definido pelo banco ao gravar
     */
    public int getIdPedido() {
        return idPedido;
    }

    /**
     * Define o identificador do pedido.
     *
     * @param idPedido o identificador do pedido
     */
    public void setIdPedido(int idPedido) {
        this.idPedido = idPedido;
    }

    /**
     * Devolve o cliente que fez o pedido.
     *
     * @return o identificador do cliente
     */
    public int getIdCliente() {return idCliente; }

    /**
     * Define o cliente que fez o pedido.
     *
     * @param idCliente o identificador do cliente
     */
    public void setIdCliente(int idCliente) { this.idCliente = idCliente; }

    /**
     * Devolve a data e a hora em que o pedido foi feito.
     *
     * @return a data e a hora do pedido
     */
    public LocalDateTime getDataHoraPedido() {
        return dataHoraPedido;
    }

    /**
     * Define a data e a hora em que o pedido foi feito.
     *
     * @param dataHoraPedido a data e a hora do pedido
     */
    public void setDataHoraPedido(LocalDateTime dataHoraPedido) {
        this.dataHoraPedido = dataHoraPedido;
    }

    /**
     * Devolve se o pedido é de balcão ou encomenda.
     *
     * @return o tipo do pedido
     */
    public TipoPedido getTipoPedido() {
        return tipoPedido;
    }

    /**
     * Define se o pedido é de balcão ou encomenda.
     *
     * @param tipoPedido o tipo do pedido
     */
    public void setTipoPedido(TipoPedido tipoPedido) {
        this.tipoPedido = tipoPedido;
    }

    /**
     * Devolve se o pedido é retirado na loja ou entregue.
     *
     * @return a forma de entrega
     */
    public FormaEntrega getFormaEntrega() {return formaEntrega; }

    /**
     * Define se o pedido é retirado na loja ou entregue.
     *
     * @param formaEntrega a forma de entrega
     */
    public void setFormaEntrega(FormaEntrega formaEntrega) {this.formaEntrega = formaEntrega; }

    /**
     * Devolve o endereço de entrega.
     *
     * @return o endereço, ou {@code null} quando o pedido é retirado na loja
     */
    public String getEndereco() {
        return endereco;
    }

    /**
     * Define o endereço de entrega.
     *
     * @param endereco o endereço, ou {@code null} quando o pedido é retirado na loja
     */
    public void setEndereco(String endereco) {
        this.endereco = endereco;
    }

    /**
     * Devolve a etapa atual do pedido.
     *
     * @return o status do pedido
     */
    public StatusPedido getStatusPedido() {
        return statusPedido;
    }

    /**
     * Muda o pedido para o status de destino, se a transição for permitida.
     *
     * @param destino o novo status do pedido
     * @throws RegraDeNegocioException se o status atual não pode ir para o destino
     *         (ver {@link StatusPedido#podeIrPara(StatusPedido)})
     */
    public void avancarPara(StatusPedido destino) {
        if (!statusPedido.podeIrPara(destino)) {
            throw new RegraDeNegocioException(
                    "Não é possível mudar o pedido de " + statusPedido + " para " + destino + ".");
        }
        statusPedido = destino;
    }

    /**
     * Cancela o pedido, levando-o para {@link StatusPedido#CANCELADO}.
     *
     * @throws RegraDeNegocioException se o pedido já está concluído ou cancelado
     */
    public void cancelar() {
        if (statusPedido.isFinal()) {
            throw new RegraDeNegocioException(
                    "Não é possível cancelar um pedido " + statusPedido + ".");
        }
        statusPedido = StatusPedido.CANCELADO;
    }

    /**
     * Devolve as observações do pedido.
     *
     * @return as observações, ou {@code null} se não houver
     */
    public String getObservacoes() {
        return observacoes;
    }

    /**
     * Define as observações do pedido.
     *
     * @param observacoes as observações, ou {@code null} se não houver
     */
    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }
}

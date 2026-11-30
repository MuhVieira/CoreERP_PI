package coreerp.pedido.model;
import jakarta.persistence.*;
import coreerp.cliente.model.Cliente;
import coreerp.cliente.model.Endereco;
import coreerp.comum.RegraDeNegocioException;
import coreerp.pedido.FormaEntrega;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.TipoPedido;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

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
 *
 * <p>No banco, o pedido é a linha da tabela {@code pedido}, ligada ao {@link Cliente} e ao
 * {@link Endereco} do M04 pelas chaves estrangeiras {@code id_cliente} e {@code id_endereco}.
 * O cliente, o endereço e os itens vêm junto quando o pedido é lido, porque o DAO fecha a
 * conexão com o banco ao terminar cada operação.</p>
 */
@Entity
@Table(name = "pedido")
public class Pedido {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pedido")
    private int idPedido;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_cliente", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_endereco")
    private Endereco endereco;

    @Column(name = "data_hora_pedido", nullable = false)
    private LocalDateTime dataHoraPedido;

    @Column(name = "data_hora_entrega")
    private LocalDateTime dataHoraEntrega;

    @Convert(converter = TipoPedidoNoBanco.class)
    @Column(name = "tipo_pedido", nullable = false, length = 30)
    private TipoPedido tipoPedido;

    @Enumerated (EnumType.STRING)
    @Column(name = "forma_entrega", nullable = false, length = 30)
    private FormaEntrega formaEntrega;

    @Enumerated (EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private StatusPedido statusPedido = StatusPedido.AGUARDANDO_PAGAMENTO;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @OrderBy("idProduto")
    private List<ItemPedido> itens = new ArrayList<>();

    @Column(name = "descricao_pedido", length = 500)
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
     * <p>O mesmo produto não entra duas vezes, porque a chave do item no banco é o pedido e o
     * produto: para mudar a quantidade, remova o item e adicione de novo.</p>
     *
     * @param item o item a acrescentar
     * @throws RegraDeNegocioException se o item for nulo, se o produto já estiver no pedido ou se
     *         o pedido já saiu de {@link StatusPedido#AGUARDANDO_PAGAMENTO}
     */
    public void adicionarItem(ItemPedido item) {
        garantirQueOsItensPodemMudar();
        if (item == null) {
            throw new RegraDeNegocioException("O item do pedido não pode ser vazio.");
        }
        for (ItemPedido existente : itens) {
            if (existente.getIdProduto() == item.getIdProduto()) {
                throw new RegraDeNegocioException("O produto com ID " + item.getIdProduto() + " já está no pedido: "
                        + "remova o item e adicione de novo com a quantidade total.");
            }
        }
        item.setPedido(this);
        itens.add(item);
    }

    /**
     * Tira um item do pedido. Ao gravar o pedido, a linha do item é apagada do banco.
     *
     * <p>O item tirado continua apontando para este pedido, porque essa ligação faz parte da
     * chave dele ({@link ItemPedidoId}). Sem ela, o Hibernate não acha o item antigo ao gravar
     * um pedido em que o mesmo produto foi tirado e colocado de novo.</p>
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
     * @return o cliente, ou {@code null} se ainda não foi informado
     */
    public Cliente getCliente() {
        return cliente;
    }

    /**
     * Define o cliente que fez o pedido.
     *
     * @param cliente o cliente cadastrado no M04
     */
    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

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
     * Devolve a data e a hora combinadas com o cliente para a entrega ou a retirada (RF01).
     *
     * @return a data e a hora combinadas, ou {@code null} nos pedidos gravados antes desta informação existir
     */
    public LocalDateTime getDataHoraEntrega() {
        return dataHoraEntrega;
    }

    /**
     * Define a data e a hora combinadas com o cliente para a entrega ou a retirada (RF01).
     *
     * @param dataHoraEntrega a data e a hora combinadas
     */
    public void setDataHoraEntrega(LocalDateTime dataHoraEntrega) {
        this.dataHoraEntrega = dataHoraEntrega;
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
     * @return um dos endereços do cliente, ou {@code null} quando o pedido é retirado na loja
     */
    public Endereco getEndereco() {
        return endereco;
    }

    /**
     * Define o endereço de entrega.
     *
     * @param endereco um dos endereços do cliente, ou {@code null} quando o pedido é retirado na loja
     */
    public void setEndereco(Endereco endereco) {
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
     * Devolve as observações do pedido, gravadas na coluna {@code descricao_pedido}.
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

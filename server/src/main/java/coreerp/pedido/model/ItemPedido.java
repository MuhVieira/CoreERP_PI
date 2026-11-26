package coreerp.pedido.model;
import jakarta.persistence.*;
import coreerp.comum.RegraDeNegocioException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Produto incluído em um pedido, com a quantidade, o preço do momento da venda e as personalizações.
 *
 * <p>O preço unitário é copiado do produto quando o item é criado, para que uma mudança
 * de preço depois não altere os pedidos já feitos.</p>
 */
@Entity
@Table(name = "item_pedido")
public class ItemPedido {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_item_pedido")
    private int idItemPedido;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fk_id_pedido", nullable = false)
    private Pedido pedido;

    @Column(name = "fk_id_produto", nullable = false)
    private int idProduto;

    @Column(name = "quantidade", nullable = false)
    private int quantidade;

    @Column(name = "preco_venda", nullable = false, precision = 10, scale = 2)
    private BigDecimal precoUnitario;

    @OneToMany(mappedBy = "itemPedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Personalizacao> personalizacoes = new ArrayList<>();

//---------------------------------------------------------------------------------------------------------------------------------------------------

    /**
     * Construtor exigido pelo JPA para montar o item lido do banco.
     */
    protected ItemPedido() {}

    /**
     * Cria um item do pedido.
     *
     * @param idProduto o identificador do produto
     * @param quantidade quantas unidades do produto, maior que zero
     * @param precoUnitario o preço de uma unidade no momento da venda, zero ou positivo
     * @throws RegraDeNegocioException se a quantidade não for maior que zero, ou se o preço
     *         unitário for nulo ou negativo
     */
    public ItemPedido(int idProduto, int quantidade, BigDecimal precoUnitario) {
        if (quantidade <= 0) {
            throw new RegraDeNegocioException("A quantidade do item deve ser maior que zero.");
        }
        if (precoUnitario == null || precoUnitario.signum() < 0) {
            throw new RegraDeNegocioException("O preço unitário do item não pode ser vazio nem negativo.");
        }
        this.idProduto = idProduto;
        this.quantidade = quantidade;
        this.precoUnitario = precoUnitario;
    }

//---------------------------------------------------------------------------------------------------------------------------------------------------

    /**
     * Acrescenta uma personalização a este item e liga a personalização ao item.
     *
     * @param personalizacao a personalização a acrescentar
     * @throws RegraDeNegocioException se a personalização for nula
     */
    public void adicionarPersonalizacao(Personalizacao personalizacao) {
        if (personalizacao == null) {
            throw new RegraDeNegocioException("A personalização não pode ser vazia.");
        }
        personalizacao.setItemPedido(this);
        personalizacoes.add(personalizacao);
    }

    /**
     * Calcula o valor do item com as personalizações.
     *
     * <p>Subtotal = (preço unitário + soma dos preços adicionais) × quantidade, com 2 casas
     * decimais e arredondamento {@link RoundingMode#HALF_UP}. O preço adicional de cada
     * personalização vale para cada unidade do item.</p>
     *
     * @return o subtotal do item
     */
    public BigDecimal calcularSubtotal() {
        BigDecimal precoComAdicionais = precoUnitario;
        for (Personalizacao personalizacao : personalizacoes) {
            precoComAdicionais = precoComAdicionais.add(personalizacao.getPrecoAdicional());
        }
        return precoComAdicionais
                .multiply(BigDecimal.valueOf(quantidade))
                .setScale(2, RoundingMode.HALF_UP);
    }

//---------------------------------------------------------------------------------------------------------------------------------------------------

    void setPedido(Pedido pedido) {
        this.pedido = pedido;
    }

    /**
     * Devolve o identificador do item.
     *
     * @return o identificador, definido pelo banco ao gravar
     */
    public int getIdItemPedido() {
        return idItemPedido;
    }

    /**
     * Devolve o produto deste item.
     *
     * @return o identificador do produto
     */
    public int getIdProduto() {
        return idProduto;
    }

    /**
     * Devolve quantas unidades do produto foram pedidas.
     *
     * @return a quantidade, maior que zero
     */
    public int getQuantidade() {
        return quantidade;
    }

    /**
     * Devolve o preço de uma unidade no momento da venda, sem as personalizações.
     *
     * @return o preço unitário
     */
    public BigDecimal getPrecoUnitario() {
        return precoUnitario;
    }

    /**
     * Devolve as personalizações do item. Para acrescentar uma, use
     * {@link #adicionarPersonalizacao(Personalizacao)}.
     *
     * @return a lista de personalizações, que não pode ser alterada
     */
    public List<Personalizacao> getPersonalizacoes() {
        return Collections.unmodifiableList(personalizacoes);
    }
}

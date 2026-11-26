package coreerp.pedido.model;
import jakarta.persistence.*;
import coreerp.comum.RegraDeNegocioException;
import coreerp.pedido.enums.TipoPersonalizacao;

import java.math.BigDecimal;

/**
 * Ingrediente adicionado ou removido de um item do pedido (RN07).
 *
 * <p>Pertence a um {@link ItemPedido} e entra no subtotal dele pelo preço adicional.
 * Os dados são validados no construtor e não mudam depois.</p>
 */
@Entity
@Table(name = "personalizacao_item")
public class Personalizacao {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_personalizacao")
    private int idPersonalizacao;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fk_id_item_pedido", nullable = false)
    private ItemPedido itemPedido;

    @Column(name = "fk_id_insumo", nullable = false)
    private int idInsumo;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false)
    private TipoPersonalizacao tipo;

    @Column(name = "quantidade", precision = 10, scale = 3)
    private BigDecimal quantidade;

    @Column(name = "preco_adicional", nullable = false, precision = 10, scale = 2)
    private BigDecimal precoAdicional;

//---------------------------------------------------------------------------------------------------------------------------------------------------

    /**
     * Construtor exigido pelo JPA para montar a personalização lida do banco.
     */
    protected Personalizacao() {}

    /**
     * Cria uma personalização de um ingrediente.
     *
     * @param idInsumo o identificador do insumo adicionado ou removido
     * @param tipo se o ingrediente é adicionado ou removido
     * @param quantidade a quantidade do ingrediente, maior que zero
     * @param precoAdicional o valor somado ao preço de cada unidade do item, zero ou positivo
     * @throws RegraDeNegocioException se o tipo for nulo, se a quantidade for nula ou não for
     *         maior que zero, ou se o preço adicional for nulo ou negativo
     */
    public Personalizacao(int idInsumo, TipoPersonalizacao tipo, BigDecimal quantidade, BigDecimal precoAdicional) {
        if (tipo == null) {
            throw new RegraDeNegocioException("Informe se o ingrediente vai ser adicionado ou removido.");
        }
        if (quantidade == null || quantidade.signum() <= 0) {
            throw new RegraDeNegocioException("A quantidade do ingrediente deve ser maior que zero.");
        }
        if (precoAdicional == null || precoAdicional.signum() < 0) {
            throw new RegraDeNegocioException("O preço adicional não pode ser negativo.");
        }
        this.idInsumo = idInsumo;
        this.tipo = tipo;
        this.quantidade = quantidade;
        this.precoAdicional = precoAdicional;
    }

//---------------------------------------------------------------------------------------------------------------------------------------------------

    void setItemPedido(ItemPedido itemPedido) {
        this.itemPedido = itemPedido;
    }

    /**
     * Devolve o identificador da personalização.
     *
     * @return o identificador, definido pelo banco ao gravar
     */
    public int getIdPersonalizacao() {
        return idPersonalizacao;
    }

    /**
     * Devolve o insumo que foi adicionado ou removido.
     *
     * @return o identificador do insumo
     */
    public int getIdInsumo() {
        return idInsumo;
    }

    /**
     * Devolve se o ingrediente foi adicionado ou removido.
     *
     * @return o tipo da personalização
     */
    public TipoPersonalizacao getTipo() {
        return tipo;
    }

    /**
     * Devolve a quantidade do ingrediente.
     *
     * @return a quantidade, maior que zero
     */
    public BigDecimal getQuantidade() {
        return quantidade;
    }

    /**
     * Devolve o valor que a personalização soma ao preço de cada unidade do item.
     *
     * @return o preço adicional, zero ou positivo
     */
    public BigDecimal getPrecoAdicional() {
        return precoAdicional;
    }
}

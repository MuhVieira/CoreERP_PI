package org.example.pedido.model;
import jakarta.persistence.*;
import org.example.comum.RegraDeNegocioException;
import org.example.pedido.enums.TipoPersonalizacao;

import java.math.BigDecimal;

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

    protected Personalizacao() {}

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

    public int getIdPersonalizacao() {
        return idPersonalizacao;
    }

    public int getIdInsumo() {
        return idInsumo;
    }

    public TipoPersonalizacao getTipo() {
        return tipo;
    }

    public BigDecimal getQuantidade() {
        return quantidade;
    }

    public BigDecimal getPrecoAdicional() {
        return precoAdicional;
    }
}

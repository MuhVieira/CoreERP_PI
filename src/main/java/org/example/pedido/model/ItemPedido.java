package org.example.pedido.model;
import jakarta.persistence.*;
import org.example.comum.RegraDeNegocioException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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

    protected ItemPedido() {}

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

    public void adicionarPersonalizacao(Personalizacao personalizacao) {
        if (personalizacao == null) {
            throw new RegraDeNegocioException("A personalização não pode ser vazia.");
        }
        personalizacao.setItemPedido(this);
        personalizacoes.add(personalizacao);
    }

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

    public int getIdItemPedido() {
        return idItemPedido;
    }

    public int getIdProduto() {
        return idProduto;
    }

    public int getQuantidade() {
        return quantidade;
    }

    public BigDecimal getPrecoUnitario() {
        return precoUnitario;
    }

    public List<Personalizacao> getPersonalizacoes() {
        return Collections.unmodifiableList(personalizacoes);
    }
}

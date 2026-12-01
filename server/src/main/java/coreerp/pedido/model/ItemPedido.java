package coreerp.pedido.model;
import jakarta.persistence.*;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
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
 *
 * <p>No banco, o item é a linha do {@code item_pedido}, cuja chave é o pedido e o produto
 * ({@link ItemPedidoId}): por isso o mesmo produto aparece uma vez só no pedido. Cada
 * {@link Personalizacao} soma o preço adicional ao {@code preco_venda} e é gravada junto, na tabela
 * {@code personalizacao_item}; a {@code observacao_restricao} fica para as restrições em texto livre.</p>
 */
@Entity
@Table(name = "item_pedido")
@IdClass(ItemPedidoId.class)
public class ItemPedido {

    private static final int TAMANHO_DA_OBSERVACAO = 200;

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_pedido", nullable = false)
    private Pedido pedido;

    @Id
    @Column(name = "id_produto", nullable = false)
    private int idProduto;

    @Column(name = "quantidade", nullable = false)
    private int quantidade;

    @Column(name = "preco_venda", nullable = false, precision = 12, scale = 2)
    private BigDecimal precoUnitario;

    @Column(name = "observacao_restricao", length = TAMANHO_DA_OBSERVACAO)
    private String observacao;

    @ElementCollection(fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @OrderBy("tipo ASC, idInsumo ASC")
    @CollectionTable(name = "personalizacao_item", joinColumns = {
            @JoinColumn(name = "id_pedido", referencedColumnName = "id_pedido"),
            @JoinColumn(name = "id_produto", referencedColumnName = "id_produto")})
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
     * Acrescenta uma personalização a este item (RN07): o preço adicional soma no preço de cada
     * unidade, e ela vale para todas as unidades do item.
     *
     * @param personalizacao a personalização a acrescentar
     * @throws RegraDeNegocioException se a personalização for nula ou se o mesmo ingrediente já
     *         tiver sido adicionado ou tirado deste item; nesse caso o item não muda
     */
    public void adicionarPersonalizacao(Personalizacao personalizacao) {
        if (personalizacao == null) {
            throw new RegraDeNegocioException("A personalização não pode ser vazia.");
        }
        boolean repetido = personalizacoes.stream().anyMatch(p -> p.getIdInsumo() == personalizacao.getIdInsumo());
        if (repetido) {
            throw new RegraDeNegocioException("O ingrediente " + personalizacao.getNomeInsumo()
                    + " já foi adicionado ou tirado deste item.");
        }
        precoUnitario = precoUnitario.add(personalizacao.getPrecoAdicional());
        personalizacoes.add(personalizacao);
    }

    /**
     * Acrescenta uma restrição ou um pedido especial do cliente à observação do item (RF10),
     * ex.: "sem lactose". Os textos ficam separados por "; ".
     *
     * @param texto o texto a acrescentar
     * @throws RegraDeNegocioException se o texto for vazio ou se a observação passar de
     *         200 caracteres; nesse caso a observação não muda
     */
    public void anotar(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new RegraDeNegocioException("A observação do item não pode ser vazia.");
        }
        String novaObservacao = observacao == null ? texto.trim() : observacao + "; " + texto.trim();
        if (novaObservacao.length() > TAMANHO_DA_OBSERVACAO) {
            throw new RegraDeNegocioException("A observação do item passa de " + TAMANHO_DA_OBSERVACAO
                    + " caracteres. Resuma as restrições e as personalizações.");
        }
        observacao = novaObservacao;
    }

    /**
     * Calcula o valor do item.
     *
     * <p>Subtotal = preço unitário (já com os adicionais das personalizações) × quantidade, com
     * 2 casas decimais e arredondamento {@link RoundingMode#HALF_UP}. O preço adicional de cada
     * personalização vale para cada unidade do item.</p>
     *
     * @return o subtotal do item
     */
    public BigDecimal calcularSubtotal() {
        return precoUnitario
                .multiply(BigDecimal.valueOf(quantidade))
                .setScale(2, RoundingMode.HALF_UP);
    }

//---------------------------------------------------------------------------------------------------------------------------------------------------

    void setPedido(Pedido pedido) {
        this.pedido = pedido;
    }

    /**
     * Devolve o identificador do produto do item.
     *
     * @return o identificador do produto
     */
    public int getIdProduto() {
        return idProduto;
    }

    /**
     * Devolve quantas unidades do produto o item tem.
     *
     * @return a quantidade, maior que zero
     */
    public int getQuantidade() {
        return quantidade;
    }

    /**
     * Devolve o preço de venda de uma unidade: o preço do produto no momento da venda mais os
     * adicionais das personalizações. É o valor gravado no {@code preco_venda}.
     *
     * @return o preço de uma unidade, zero ou positivo
     */
    public BigDecimal getPrecoUnitario() {
        return precoUnitario;
    }

    /**
     * Devolve a observação do item: as restrições anotadas e as personalizações, por extenso.
     *
     * @return a observação, ex.: {@code "sem lactose; com Granulado"}, ou {@code null} se não houver
     */
    public String getObservacao() {
        return observacao;
    }

    /**
     * Devolve as personalizações feitas neste item desde que ele foi criado. Um item lido do
     * banco volta sem elas: o preço e a observação já as incluem.
     *
     * @return a lista de personalizações, que não pode ser alterada
     */
    public List<Personalizacao> getPersonalizacoes() {
        return Collections.unmodifiableList(personalizacoes);
    }
}

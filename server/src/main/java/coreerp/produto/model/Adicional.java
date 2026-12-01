package coreerp.produto.model;

import coreerp.insumo.model.Insumo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * Um item do cardápio de adicionais (RN07, RF14). Mapeia a tabela {@code adicional}.
 *
 * <p>É o insumo que o atendente pode acrescentar a um produto do pedido: a porção sai do estoque
 * junto com a ficha técnica e o preço soma ao preço de cada unidade do produto. Cada insumo aparece
 * uma vez só no cardápio.</p>
 */
@Entity
@Table(name = "adicional")
public class Adicional {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_adicional")
    private int idAdicional;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_insumo", nullable = false, unique = true)
    private Insumo insumo;

    @Column(name = "quantidade", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidade;

    @Column(name = "preco", nullable = false, precision = 12, scale = 2)
    private BigDecimal preco;

    /**
     * Construtor vazio exigido pelo Hibernate.
     */
    public Adicional() {
    }

    /**
     * Cria um adicional novo, ainda sem identificador.
     *
     * @param insumo     o insumo acrescentado
     * @param quantidade a porção por unidade do produto, na unidade do insumo
     * @param preco      o preço por unidade do produto
     */
    public Adicional(Insumo insumo, BigDecimal quantidade, BigDecimal preco) {
        this.insumo = insumo;
        this.quantidade = quantidade;
        this.preco = preco;
    }

    /**
     * @return o identificador do adicional
     */
    public int getIdAdicional() {
        return idAdicional;
    }

    /**
     * @param idAdicional o identificador do adicional
     */
    public void setIdAdicional(int idAdicional) {
        this.idAdicional = idAdicional;
    }

    /**
     * @return o insumo acrescentado
     */
    public Insumo getInsumo() {
        return insumo;
    }

    /**
     * @return a porção por unidade do produto, na unidade do insumo
     */
    public BigDecimal getQuantidade() {
        return quantidade;
    }

    /**
     * @param quantidade a nova porção por unidade do produto
     */
    public void setQuantidade(BigDecimal quantidade) {
        this.quantidade = quantidade;
    }

    /**
     * @return o preço por unidade do produto
     */
    public BigDecimal getPreco() {
        return preco;
    }

    /**
     * @param preco o novo preço por unidade do produto
     */
    public void setPreco(BigDecimal preco) {
        this.preco = preco;
    }
}

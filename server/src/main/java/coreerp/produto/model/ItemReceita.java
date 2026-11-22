package coreerp.produto.model;

import coreerp.insumo.model.Insumo;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import java.math.BigDecimal;

/**
 * Item da ficha técnica de um produto: insumo e a quantidade dele usada
 * para fazer uma unidade do produto (ex.: 300 g de farinha para um bolo).
 *
 * Gravado na tabela {@code receita} junto com o produto: o item não tem
 * identificador próprio e só existe dentro do produto (composição).
 * A quantidade usa a mesma unidade de medida do insumo.
 */
@Embeddable
public class ItemReceita {

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_insumo", nullable = false)
    private Insumo insumo;

    @Column(name = "quantidade_utilizada", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidadeUtilizada;

    /**
     * Construtor vazio, exigido por bibliotecas que montam o objeto sozinhas.
     */
    public ItemReceita() {
    }

    /**
     * Cria um item da ficha técnica.
     *
     * @param insumo              o insumo usado no produto
     * @param quantidadeUtilizada quantidade do insumo usada em uma unidade do produto,
     *                            na unidade de medida do insumo
     */
    public ItemReceita(Insumo insumo, BigDecimal quantidadeUtilizada) {
        this.insumo = insumo;
        this.quantidadeUtilizada = quantidadeUtilizada;
    }

    /**
     * Calcula quanto custa em uma unidade do produto:
     * a quantidade utilizada vezes o custo unitário do insumo.
     *
     * @return o custo do item (ex.: 300 g × R$ 0,0065 = R$ 1,95)
     */
    public BigDecimal calcularCusto() {
        return quantidadeUtilizada.multiply(insumo.getCustoUnitario());
    }

    /**
     * Retorna o insumo deste item.
     *
     * @return o insumo usado no produto
     */
    public Insumo getInsumo() {
        return insumo;
    }

    /**
     * Altera o insumo deste item.
     *
     * @param insumo o novo insumo
     */
    public void setInsumo(Insumo insumo) {
        this.insumo = insumo;
    }

    /**
     * Retorna a quantidade do insumo usada em uma unidade do produto.
     *
     * @return a quantidade utilizada, na unidade de medida do insumo
     */
    public BigDecimal getQuantidadeUtilizada() {
        return quantidadeUtilizada;
    }

    /**
     * Altera a quantidade do insumo usada em uma unidade do produto.
     *
     * @param quantidadeUtilizada a nova quantidade, na unidade de medida do insumo
     */
    public void setQuantidadeUtilizada(BigDecimal quantidadeUtilizada) {
        this.quantidadeUtilizada = quantidadeUtilizada;
    }

    @Override
    public String toString() {
        return "ItemReceita{insumo=" + (insumo == null ? null : insumo.getNome())
                + ", quantidadeUtilizada=" + quantidadeUtilizada + '}';
    }
}
package coreerp.dashboard;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Quanto um produto vendeu no período, com o custo pela ficha técnica (RF15, RF16).
 *
 * @param idProduto  o produto
 * @param nome       o nome do produto
 * @param quantidade quantas unidades foram vendidas
 * @param receita    a soma dos itens vendidos, pelo preço do dia da venda (RN14)
 * @param custo      o custo dos insumos dessas unidades pela ficha técnica (CMV)
 */
public record ProdutoVendidoDTO(int idProduto, String nome, int quantidade, BigDecimal receita, BigDecimal custo)
        implements Serializable {

    /**
     * O lucro bruto do produto no período.
     *
     * @return a receita menos o custo
     */
    public BigDecimal lucroBruto() {
        return receita.subtract(custo);
    }

    /**
     * A margem bruta do produto, em porcentagem da receita.
     *
     * @return a margem com 1 casa, ex.: {@code 61.9}; zero se não houve receita
     */
    public BigDecimal margem() {
        return ResultadoDoPeriodoDTO.porcentagem(lucroBruto(), receita);
    }

    /**
     * O custo médio de uma unidade.
     *
     * @return o custo dividido pela quantidade, com 2 casas; zero se nada foi vendido
     */
    public BigDecimal custoUnitario() {
        return quantidade == 0 ? BigDecimal.ZERO.setScale(2)
                : custo.divide(BigDecimal.valueOf(quantidade), 2, RoundingMode.HALF_UP);
    }
}

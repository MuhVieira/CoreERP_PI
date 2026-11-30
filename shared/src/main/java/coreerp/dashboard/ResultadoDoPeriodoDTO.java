package coreerp.dashboard;

import coreerp.pedido.StatusPedido;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * O resultado da loja num período (RF16, RN05), calculado no servidor pelos pedidos gravados.
 *
 * <p>Contam os pedidos registrados no período (pela data do pedido), menos os cancelados. As contas
 * são:</p>
 * <pre>
 *   faturamento   = itens vendidos + taxa de entrega cobrada do cliente
 *   lucro bruto   = faturamento − custo dos insumos pela ficha técnica (CMV)
 *   lucro líquido = lucro bruto − taxas das formas de pagamento − custo das entregas − gastos gerais
 * </pre>
 *
 * @param inicio           o primeiro dia do período, inclusive
 * @param fim              o último dia do período, inclusive
 * @param pedidos          quantos pedidos (sem os cancelados) foram registrados no período
 * @param entregas         quantos desses pedidos são de entrega
 * @param retiradas        quantos desses pedidos são de retirada no balcão
 * @param faturamento      os itens vendidos mais a taxa de entrega cobrada
 * @param custoInsumos     o custo dos insumos dos itens vendidos, pela ficha técnica de hoje
 * @param taxasDePagamento o que as formas de pagamento descontaram (valor pago − valor líquido)
 * @param custoDeEntrega   o custo do deslocamento das entregas desses pedidos
 * @param gastosGerais     as contas pagas no período (aluguel, energia, gás...), vindas do Financeiro
 * @param porStatus        quantos pedidos do período estão em cada status, incluindo os cancelados
 * @param dias             o faturamento e o lucro bruto de cada dia do período
 * @param produtos         os produtos vendidos, do que mais faturou para o que menos faturou
 */
public record ResultadoDoPeriodoDTO(LocalDate inicio, LocalDate fim, int pedidos, int entregas, int retiradas,
                                    BigDecimal faturamento, BigDecimal custoInsumos, BigDecimal taxasDePagamento,
                                    BigDecimal custoDeEntrega, BigDecimal gastosGerais,
                                    Map<StatusPedido, Integer> porStatus, List<DiaDoResultadoDTO> dias,
                                    List<ProdutoVendidoDTO> produtos) implements Serializable {

    private static final BigDecimal CEM = new BigDecimal("100");

    /**
     * Guarda cópias das coleções, para o resultado não mudar depois de montado.
     */
    public ResultadoDoPeriodoDTO {
        EnumMap<StatusPedido, Integer> copia = new EnumMap<>(StatusPedido.class);
        copia.putAll(porStatus);
        porStatus = Collections.unmodifiableMap(copia);
        dias = List.copyOf(dias);
        produtos = List.copyOf(produtos);
    }

    /**
     * O lucro bruto do período.
     *
     * @return o faturamento menos o custo dos insumos
     */
    public BigDecimal lucroBruto() {
        return faturamento.subtract(custoInsumos);
    }

    /**
     * O lucro líquido do período (RN05, sem imposto estimado).
     *
     * @return o lucro bruto menos as taxas de pagamento, o custo das entregas e os gastos gerais
     */
    public BigDecimal lucroLiquido() {
        return lucroBruto().subtract(taxasDePagamento).subtract(custoDeEntrega).subtract(gastosGerais);
    }

    /**
     * A margem bruta, em porcentagem do faturamento.
     *
     * @return a margem com 1 casa, ex.: {@code 61.9}; zero se não houve faturamento
     */
    public BigDecimal margemBruta() {
        return porcentagem(lucroBruto(), faturamento);
    }

    /**
     * O valor médio de um pedido no período.
     *
     * @return o faturamento dividido pelos pedidos, com 2 casas; zero se não houve pedido
     */
    public BigDecimal ticketMedio() {
        return pedidos == 0 ? BigDecimal.ZERO.setScale(2)
                : faturamento.divide(BigDecimal.valueOf(pedidos), 2, RoundingMode.HALF_UP);
    }

    /**
     * Quantos pedidos do período estão num status.
     *
     * @param status o status
     * @return a quantidade, ou zero
     */
    public int quantosEm(StatusPedido status) {
        return porStatus.getOrDefault(status, 0);
    }

    /**
     * Uma parte em porcentagem do todo, com 1 casa.
     *
     * @param parte a parte
     * @param todo  o todo
     * @return a porcentagem; zero se o todo for zero
     */
    static BigDecimal porcentagem(BigDecimal parte, BigDecimal todo) {
        if (todo.signum() == 0) {
            return BigDecimal.ZERO.setScale(1);
        }
        return parte.multiply(CEM).divide(todo, 1, RoundingMode.HALF_UP);
    }
}

package coreerp.pagamento.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.pagamento.FormaPagamento;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * O percentual da taxa de cada forma de pagamento, parametrizado pelo comerciante (RF06, RF14).
 *
 * <p>Enquanto o M12 (Parâmetros) não existe, o servidor usa {@link #padrao()}, com as taxas dos
 * dados de exemplo do banco.</p>
 *
 * @param percentuais o percentual de cada forma, de 0 a 100 (ex.: {@code 3.5} para 3,5%)
 */
public record TaxasDePagamento(Map<FormaPagamento, BigDecimal> percentuais) {

    private static final BigDecimal CEM = new BigDecimal("100");

    /**
     * Confere as taxas e guarda uma cópia que não pode ser alterada.
     *
     * @throws RegraDeNegocioException se faltar a taxa de alguma forma de pagamento ou se alguma
     *         estiver fora de 0 a 100
     */
    public TaxasDePagamento {
        if (percentuais == null) {
            throw new RegraDeNegocioException("Informe as taxas das formas de pagamento.");
        }
        EnumMap<FormaPagamento, BigDecimal> copia = new EnumMap<>(FormaPagamento.class);
        for (FormaPagamento forma : FormaPagamento.values()) {
            BigDecimal percentual = percentuais.get(forma);
            if (percentual == null || percentual.signum() < 0 || percentual.compareTo(CEM) > 0) {
                throw new RegraDeNegocioException("A taxa de " + forma.getNomeExibicao()
                        + " deve ficar entre 0% e 100%.");
            }
            copia.put(forma, percentual);
        }
        percentuais = Collections.unmodifiableMap(copia);
    }

    /**
     * Devolve as taxas usadas até o M12 existir, as mesmas do {@code 03_dados.sql}: dinheiro e Pix
     * sem taxa, cartão de crédito 3,5%, cartão de débito 1,5% e boleto 1%.
     *
     * @return as taxas padrão
     */
    public static TaxasDePagamento padrao() {
        return new TaxasDePagamento(Map.of(
                FormaPagamento.DINHEIRO, BigDecimal.ZERO,
                FormaPagamento.PIX, BigDecimal.ZERO,
                FormaPagamento.CARTAO_CREDITO, new BigDecimal("3.5"),
                FormaPagamento.CARTAO_DEBITO, new BigDecimal("1.5"),
                FormaPagamento.BOLETO, new BigDecimal("1")));
    }

    /**
     * Devolve o percentual da taxa de uma forma de pagamento.
     *
     * @param forma a forma de pagamento
     * @return o percentual, de 0 a 100
     */
    public BigDecimal percentualDe(FormaPagamento forma) {
        return percentuais.get(forma);
    }
}

package coreerp.pedido.service;

import coreerp.comum.RegraDeNegocioException;

import java.math.BigDecimal;

/**
 * Parâmetros do comerciante usados nas regras de pedidos (RN02, RF14).
 *
 * <p>Uma grande encomenda é um pedido do tipo {@code ENCOMENDA} com total a partir de
 * {@code valorMinimoGrandeEncomenda}; ela só vai para a cozinha com {@code percentualSinal}
 * do total pago. Enquanto o M12 (Parâmetros) não existe, o servidor usa {@link #padrao()}.</p>
 *
 * @param percentualSinal            o percentual mínimo de sinal, de 0 a 100 (ex.: {@code 50})
 * @param valorMinimoGrandeEncomenda o total a partir do qual a encomenda é grande
 */
public record ParametrosDoPedido(BigDecimal percentualSinal, BigDecimal valorMinimoGrandeEncomenda) {

    private static final BigDecimal CEM = new BigDecimal("100");

    /**
     * Confere os parâmetros.
     *
     * @throws RegraDeNegocioException se o percentual estiver fora de 0 a 100 ou se o valor mínimo
     *         for vazio ou negativo
     */
    public ParametrosDoPedido {
        if (percentualSinal == null || percentualSinal.signum() < 0 || percentualSinal.compareTo(CEM) > 0) {
            throw new RegraDeNegocioException("O percentual do sinal deve ficar entre 0 e 100.");
        }
        if (valorMinimoGrandeEncomenda == null || valorMinimoGrandeEncomenda.signum() < 0) {
            throw new RegraDeNegocioException("O valor mínimo da grande encomenda não pode ser vazio nem negativo.");
        }
    }

    /**
     * Devolve os parâmetros usados até o M12 existir: sinal de 50% (texto da RN02) para
     * encomendas a partir de R$ 500,00.
     *
     * @return os parâmetros padrão
     */
    public static ParametrosDoPedido padrao() {
        return new ParametrosDoPedido(new BigDecimal("50"), new BigDecimal("500.00"));
    }
}

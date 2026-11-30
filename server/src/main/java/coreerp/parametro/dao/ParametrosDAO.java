package coreerp.parametro.dao;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Onde ficam guardados os parâmetros que o usuário Administrativo muda sem alterar o código
 * (M12, RF14).
 *
 * <p>Cada parâmetro é um número com um nome ({@link #PERCENTUAL_SINAL},
 * {@link #VALOR_MINIMO_GRANDE_ENCOMENDA} e uma taxa por forma de pagamento, {@link #taxaDe(String)}).
 * Os dados da loja são textos com o prefixo {@link #PREFIXO_DA_LOJA}.
 * O banco não tem tabela de parâmetros, então a versão do servidor grava num arquivo
 * ({@link ParametrosEmArquivoDAO}).</p>
 */
public interface ParametrosDAO {

    /** O percentual do sinal da grande encomenda (RN02). */
    String PERCENTUAL_SINAL = "pedido.percentualSinal";

    /** O valor a partir do qual a encomenda é grande e pede sinal (RN02). */
    String VALOR_MINIMO_GRANDE_ENCOMENDA = "pedido.valorMinimoGrandeEncomenda";

    /** O começo do nome de cada dado da loja (ex.: {@code "loja.nome"}). */
    String PREFIXO_DA_LOJA = "loja.";

    /**
     * O nome do parâmetro da taxa de uma forma de pagamento.
     *
     * @param forma o nome da constante da forma, ex.: {@code "PIX"}
     * @return o nome do parâmetro, ex.: {@code "pagamento.taxa.PIX"}
     */
    static String taxaDe(String forma) {
        return "pagamento.taxa." + forma;
    }

    /**
     * Busca um parâmetro gravado.
     *
     * @param nome o nome do parâmetro
     * @return o valor, ou {@code null} se ninguém mudou o padrão ainda
     */
    BigDecimal buscarNumero(String nome);

    /**
     * Grava um parâmetro no lugar do anterior.
     *
     * @param nome  o nome do parâmetro
     * @param valor o valor novo, já conferido pelo service
     */
    void salvarNumero(String nome, BigDecimal valor);

    /**
     * Busca um parâmetro de texto gravado.
     *
     * @param nome o nome do parâmetro
     * @return o texto, ou {@code null} se ninguém gravou ainda
     */
    String buscarTexto(String nome);

    /**
     * Grava vários parâmetros de texto de uma vez, no lugar dos anteriores: ou grava todos, ou nenhum.
     *
     * @param valores o nome e o valor de cada parâmetro, já conferidos pelo service
     */
    void salvarTextos(Map<String, String> valores);

    /**
     * Busca o percentual do sinal gravado.
     *
     * @return o percentual, de 0 a 100, ou {@code null} se ninguém mudou o padrão ainda
     */
    default BigDecimal buscarPercentualSinal() {
        return buscarNumero(PERCENTUAL_SINAL);
    }

    /**
     * Grava o percentual do sinal no lugar do anterior.
     *
     * @param percentual o percentual novo, já conferido pelo service
     */
    default void salvarPercentualSinal(BigDecimal percentual) {
        salvarNumero(PERCENTUAL_SINAL, percentual);
    }
}

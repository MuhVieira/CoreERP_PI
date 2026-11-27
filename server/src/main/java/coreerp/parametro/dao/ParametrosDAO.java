package coreerp.parametro.dao;

import java.math.BigDecimal;

/**
 * Onde ficam guardados os parâmetros que o usuário Administrativo muda sem alterar o código
 * (M12, RF14).
 *
 * <p>Por enquanto guarda só o percentual do sinal (RN02). O banco ainda não tem tabela de
 * parâmetros, então a versão do servidor grava num arquivo ({@link ParametrosEmArquivoDAO}).</p>
 */
public interface ParametrosDAO {

    /**
     * Busca o percentual do sinal gravado.
     *
     * @return o percentual, de 0 a 100, ou {@code null} se ninguém mudou o padrão ainda
     */
    BigDecimal buscarPercentualSinal();

    /**
     * Grava o percentual do sinal no lugar do anterior.
     *
     * @param percentual o percentual novo, já conferido pelo service
     */
    void salvarPercentualSinal(BigDecimal percentual);
}

package coreerp.parametro.dao;

import java.math.BigDecimal;

/**
 * {@link ParametrosDAO} que guarda os parâmetros só na memória, para os testes e para rodar
 * sem arquivo. Tudo se perde quando o programa fecha.
 */
public class ParametrosEmMemoriaDAO implements ParametrosDAO {

    private BigDecimal percentualSinal;

    /** Cria o DAO sem nenhum parâmetro gravado. */
    public ParametrosEmMemoriaDAO() {
    }

    @Override
    public BigDecimal buscarPercentualSinal() {
        return percentualSinal;
    }

    @Override
    public void salvarPercentualSinal(BigDecimal percentual) {
        this.percentualSinal = percentual;
    }
}

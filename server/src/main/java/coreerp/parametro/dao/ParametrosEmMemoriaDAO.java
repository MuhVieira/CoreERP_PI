package coreerp.parametro.dao;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Parâmetros guardados só na memória, para os testes: somem quando o programa fecha.
 */
public class ParametrosEmMemoriaDAO implements ParametrosDAO {

    private final Map<String, BigDecimal> valores = new HashMap<>();
    private final Map<String, String> textos = new HashMap<>();

    /** Cria o DAO sem nenhum parâmetro gravado: tudo vale o padrão. */
    public ParametrosEmMemoriaDAO() {
    }

    @Override
    public BigDecimal buscarNumero(String nome) {
        return valores.get(nome);
    }

    @Override
    public void salvarNumero(String nome, BigDecimal valor) {
        valores.put(nome, valor);
    }

    @Override
    public String buscarTexto(String nome) {
        return textos.get(nome);
    }

    @Override
    public void salvarTextos(Map<String, String> novos) {
        textos.putAll(novos);
    }
}

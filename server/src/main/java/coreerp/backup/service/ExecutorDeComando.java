package coreerp.backup.service;

import java.util.List;

/**
 * Roda um programa do sistema e devolve o código de saída. O servidor liga ao {@link ProcessBuilder};
 * os testes usam um falso.
 */
@FunctionalInterface
public interface ExecutorDeComando {

    /**
     * Roda o comando e espera ele terminar.
     *
     * @param comando o programa e os argumentos, um por item (sem passar pelo shell)
     * @return o código de saída (zero é sucesso) e o que o programa escreveu no erro
     */
    Resultado rodar(List<String> comando);

    /**
     * O fim de um comando.
     *
     * @param codigo o código de saída
     * @param erro   o que o programa escreveu na saída de erro
     */
    record Resultado(int codigo, String erro) {
    }
}

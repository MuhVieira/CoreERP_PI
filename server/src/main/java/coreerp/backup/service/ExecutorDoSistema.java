package coreerp.backup.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Roda um programa do sistema com o {@link ProcessBuilder}, sem passar pelo shell.
 *
 * <p>As variáveis de ambiente extras (ex.: {@code PGPASSWORD}, quando a senha do banco veio da
 * configuração do servidor) vão só para o processo filho: não aparecem na linha de comando.</p>
 */
public class ExecutorDoSistema implements ExecutorDeComando {

    /** Quanto tempo esperar o programa terminar, em minutos. */
    public static final int MINUTOS_DE_ESPERA = 30;

    private final Map<String, String> ambiente;

    /**
     * Cria o executor.
     *
     * @param ambiente variáveis de ambiente a mais para o programa
     */
    public ExecutorDoSistema(Map<String, String> ambiente) {
        this.ambiente = Map.copyOf(ambiente);
    }

    @Override
    public Resultado rodar(List<String> comando) {
        ProcessBuilder construtor = new ProcessBuilder(comando).redirectOutput(ProcessBuilder.Redirect.DISCARD);
        construtor.environment().putAll(ambiente);
        try {
            Process processo = construtor.start();
            byte[] erro = processo.getErrorStream().readAllBytes();
            if (!processo.waitFor(MINUTOS_DE_ESPERA, TimeUnit.MINUTES)) {
                processo.destroyForcibly();
                return new Resultado(-1, comando.getFirst() + " passou de " + MINUTOS_DE_ESPERA + " minutos e foi parado.");
            }
            return new Resultado(processo.exitValue(), new String(erro, StandardCharsets.UTF_8));
        } catch (IOException e) {
            return new Resultado(127, comando.getFirst() + " não foi encontrado no servidor. Instale o cliente do "
                    + "PostgreSQL (pacote postgresql-client) ou coloque a pasta bin dele no PATH.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Resultado(-1, "A cópia foi interrompida.");
        }
    }
}

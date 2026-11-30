package coreerp.parametro.dao;

import coreerp.comum.RegraDeNegocioException;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Properties;

/**
 * {@link ParametrosDAO} que grava os parâmetros num arquivo {@code .properties} na máquina do
 * servidor, para eles continuarem valendo depois que o servidor reinicia.
 *
 * <p>O arquivo tem uma linha por parâmetro (ex.: {@code pedido.percentualSinal=50}). Se ele não
 * existe, nenhum parâmetro foi mudado e o service usa o padrão. A gravação escreve primeiro um
 * arquivo temporário na mesma pasta e depois troca um pelo outro, para o arquivo nunca ficar pela
 * metade se o servidor cair no meio.</p>
 */
public class ParametrosEmArquivoDAO implements ParametrosDAO {

    private final Path arquivo;

    /**
     * Cria o DAO sobre um arquivo, que não precisa existir ainda.
     *
     * @param arquivo o caminho do arquivo de parâmetros
     */
    public ParametrosEmArquivoDAO(Path arquivo) {
        this.arquivo = arquivo;
    }

    /**
     * {@inheritDoc}
     *
     * @throws RegraDeNegocioException se o arquivo não puder ser lido ou tiver um valor que não é
     *         número
     */
    @Override
    public synchronized BigDecimal buscarNumero(String nome) {
        String valor = ler().getProperty(nome);
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(valor.trim());
        } catch (NumberFormatException e) {
            throw new RegraDeNegocioException("O arquivo de parâmetros " + arquivo + " tem um valor que não é "
                    + "número em " + nome + ": " + valor + ".");
        }
    }

    @Override
    public synchronized void salvarNumero(String nome, BigDecimal valor) {
        Properties parametros = ler();
        parametros.setProperty(nome, valor.toPlainString());
        gravar(parametros);
    }

    @Override
    public synchronized String buscarTexto(String nome) {
        return ler().getProperty(nome);
    }

    @Override
    public synchronized void salvarTextos(Map<String, String> valores) {
        Properties parametros = ler();
        valores.forEach(parametros::setProperty);
        gravar(parametros);
    }

    /**
     * Troca o arquivo inteiro de uma vez: grava num temporário ao lado e move por cima.
     *
     * @param parametros todos os parâmetros, os antigos e os novos
     * @throws RegraDeNegocioException se não conseguir gravar
     */
    private void gravar(Properties parametros) {
        try {
            Path pasta = arquivo.toAbsolutePath().getParent();
            Files.createDirectories(pasta);
            Path temporario = Files.createTempFile(pasta, "parametros", ".tmp");
            try (Writer escrita = Files.newBufferedWriter(temporario, StandardCharsets.UTF_8)) {
                parametros.store(escrita, "Parametros do CoreERP (M12), alterados pelo usuario Administrativo");
            }
            Files.move(temporario, arquivo, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new RegraDeNegocioException("Não foi possível gravar o arquivo de parâmetros " + arquivo
                    + ": " + e.getMessage());
        }
    }

    private Properties ler() {
        Properties parametros = new Properties();
        if (!Files.exists(arquivo)) {
            return parametros;
        }
        try (Reader leitura = Files.newBufferedReader(arquivo, StandardCharsets.UTF_8)) {
            parametros.load(leitura);
        } catch (IOException e) {
            throw new RegraDeNegocioException("Não foi possível ler o arquivo de parâmetros " + arquivo
                    + ": " + e.getMessage());
        }
        return parametros;
    }
}

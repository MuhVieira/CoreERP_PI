package coreerp.backup.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * A pasta das cópias no disco do servidor. É criada na primeira cópia, se ainda não existir.
 */
public class PastaNoDisco implements PastaDeCopias {

    private final Path pasta;

    /**
     * Cria o acesso à pasta.
     *
     * @param pasta onde as cópias ficam
     */
    public PastaNoDisco(Path pasta) {
        this.pasta = pasta.toAbsolutePath();
    }

    @Override
    public String caminho(String nome) {
        try {
            Files.createDirectories(pasta);
        } catch (IOException e) {
            throw new UncheckedIOException("Não deu para criar a pasta das cópias " + pasta, e);
        }
        return pasta.resolve(nome).toString();
    }

    @Override
    public List<String> listar() {
        if (!Files.isDirectory(pasta)) {
            return List.of();
        }
        try (Stream<Path> arquivos = Files.list(pasta)) {
            return arquivos.filter(Files::isRegularFile).map(p -> p.getFileName().toString()).toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Não deu para ler a pasta das cópias " + pasta, e);
        }
    }

    @Override
    public long tamanho(String nome) {
        try {
            return Files.size(pasta.resolve(nome));
        } catch (IOException e) {
            return -1;
        }
    }

    @Override
    public void apagar(String nome) {
        try {
            Files.deleteIfExists(pasta.resolve(nome));
        } catch (IOException e) {
            throw new UncheckedIOException("Não deu para apagar a cópia " + nome, e);
        }
    }
}

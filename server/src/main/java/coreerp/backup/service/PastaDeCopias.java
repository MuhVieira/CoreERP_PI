package coreerp.backup.service;

import java.util.List;

/**
 * A pasta onde as cópias ficam no servidor. O servidor liga ao sistema de arquivos; os testes usam
 * uma falsa.
 */
public interface PastaDeCopias {

    /**
     * O caminho completo de um arquivo na pasta.
     *
     * @param nome o nome do arquivo
     * @return o caminho
     */
    String caminho(String nome);

    /**
     * Os nomes dos arquivos que estão na pasta.
     *
     * @return os nomes, em qualquer ordem
     */
    List<String> listar();

    /**
     * O tamanho de um arquivo.
     *
     * @param nome o nome do arquivo
     * @return o tamanho em bytes, ou {@code -1} se não existir
     */
    long tamanho(String nome);

    /**
     * Apaga um arquivo.
     *
     * @param nome o nome do arquivo
     */
    void apagar(String nome);
}

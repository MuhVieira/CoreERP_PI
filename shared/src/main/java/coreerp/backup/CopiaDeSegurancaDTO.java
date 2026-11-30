package coreerp.backup;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * O resultado de uma cópia de segurança do banco (RNF05).
 *
 * @param arquivo   o caminho do arquivo gerado no servidor
 * @param feitaEm   quando a cópia terminou
 * @param bytes     o tamanho do arquivo
 * @param apagadas  as cópias antigas apagadas para manter só as mais recentes
 */
public record CopiaDeSegurancaDTO(String arquivo, LocalDateTime feitaEm, long bytes, List<String> apagadas)
        implements Serializable {

    /**
     * Guarda uma cópia da lista.
     */
    public CopiaDeSegurancaDTO {
        apagadas = List.copyOf(apagadas);
    }
}

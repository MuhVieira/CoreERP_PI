package coreerp.importacao;

import java.io.Serializable;
import java.util.List;

/**
 * O que a conferência ou a importação de um CSV encontrou (RF19).
 *
 * @param validas  as linhas certas
 * @param erros    os problemas, linha a linha
 * @param gravadas quantos insumos foram gravados (zero na conferência ou se houve erro)
 */
public record ResultadoDaImportacaoDTO(List<LinhaDeInsumoDTO> validas, List<ErroDeImportacaoDTO> erros, int gravadas)
        implements Serializable {

    /**
     * Guarda cópias das listas, para o resultado não mudar depois de montado.
     */
    public ResultadoDaImportacaoDTO {
        validas = List.copyOf(validas);
        erros = List.copyOf(erros);
    }

    /**
     * Diz se o arquivo pode ser gravado: tem pelo menos uma linha e nenhum erro.
     *
     * @return {@code true} se pode gravar
     */
    public boolean podeGravar() {
        return erros.isEmpty() && !validas.isEmpty();
    }
}

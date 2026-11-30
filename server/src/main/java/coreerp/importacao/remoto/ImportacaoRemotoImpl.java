package coreerp.importacao.remoto;

import coreerp.importacao.ImportacaoRemoto;
import coreerp.importacao.ResultadoDaImportacaoDTO;
import coreerp.importacao.service.ImportacaoDeInsumosService;

/**
 * A carga inicial por planilha pela rede (implementa o {@link ImportacaoRemoto} do {@code shared}).
 */
public class ImportacaoRemotoImpl implements ImportacaoRemoto {

    private final ImportacaoDeInsumosService insumos;

    /**
     * Cria a implementação.
     *
     * @param insumos a importação de insumos
     */
    public ImportacaoRemotoImpl(ImportacaoDeInsumosService insumos) {
        this.insumos = insumos;
    }

    @Override
    public ResultadoDaImportacaoDTO conferirInsumos(String conteudo) {
        return insumos.conferir(conteudo);
    }

    @Override
    public ResultadoDaImportacaoDTO importarInsumos(String conteudo) {
        return insumos.importar(conteudo);
    }
}

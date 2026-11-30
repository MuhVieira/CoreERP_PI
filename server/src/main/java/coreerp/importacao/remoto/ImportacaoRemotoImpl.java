package coreerp.importacao.remoto;

import coreerp.importacao.ImportacaoRemoto;
import coreerp.importacao.LinhaDeInsumoDTO;
import coreerp.importacao.ResultadoDaImportacaoDTO;
import coreerp.importacao.service.ImportacaoDeInsumosService;
import coreerp.importacao.service.LeitorDeCsvDeInsumos;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.service.ConferenciaDePapel;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * A carga inicial por planilha pela rede (implementa o {@link ImportacaoRemoto} do {@code shared}).
 */
public class ImportacaoRemotoImpl implements ImportacaoRemoto {

    private final LeitorDeCsvDeInsumos leitor;
    private final Predicate<String> jaCadastrado;
    private final BiConsumer<Integer, List<LinhaDeInsumoDTO>> gravar;
    private final ConferenciaDePapel papeis;

    /**
     * Cria a implementação.
     *
     * @param leitor       quem lê e confere o CSV
     * @param jaCadastrado diz se já existe um insumo com o nome
     * @param gravar       grava as linhas de uma vez, com quem importou
     * @param papeis       a conferência de quem pode importar
     */
    public ImportacaoRemotoImpl(LeitorDeCsvDeInsumos leitor, Predicate<String> jaCadastrado,
                                BiConsumer<Integer, List<LinhaDeInsumoDTO>> gravar, ConferenciaDePapel papeis) {
        this.leitor = leitor;
        this.jaCadastrado = jaCadastrado;
        this.gravar = gravar;
        this.papeis = papeis;
    }

    @Override
    public ResultadoDaImportacaoDTO conferirInsumos(String conteudo) {
        return new ImportacaoDeInsumosService(leitor, jaCadastrado, linhas -> {
            throw new IllegalStateException("A conferência não grava.");
        }).conferir(conteudo);
    }

    @Override
    public ResultadoDaImportacaoDTO importarInsumos(long idQuemFaz, String conteudo) {
        Funcionario quem = papeis.gestao(idQuemFaz, "importar insumos");
        return new ImportacaoDeInsumosService(leitor, jaCadastrado,
                linhas -> gravar.accept(quem.getIdFuncionario(), linhas)).importar(conteudo);
    }
}

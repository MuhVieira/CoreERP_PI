package coreerp.importacao.remoto;

import coreerp.comum.RegraDeNegocioException;
import coreerp.importacao.LinhaDeInsumoDTO;
import coreerp.importacao.ResultadoDaImportacaoDTO;
import coreerp.importacao.service.LeitorDeCsvDeInsumos;
import coreerp.usuario.Papel;
import coreerp.usuario.service.CenarioDeUsuarios;
import coreerp.usuario.service.ConferenciaDePapel;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImportacaoRemotoImplTest {

    private static final String CSV = LeitorDeCsvDeInsumos.CABECALHO + "\nGlucose de milho;g;500;0,0300;\n"
            + "Corante vermelho;ml;50;0,1200;31/03/2027\n";

    private final CenarioDeUsuarios cenario = new CenarioDeUsuarios();
    private final List<Integer> quemGravou = new ArrayList<>();
    private final List<LinhaDeInsumoDTO> gravadas = new ArrayList<>();
    private final ImportacaoRemotoImpl remoto = new ImportacaoRemotoImpl(new LeitorDeCsvDeInsumos(),
            nome -> nome.equalsIgnoreCase("Farinha de trigo"), (id, linhas) -> {
                quemGravou.add(id);
                gravadas.addAll(linhas);
            }, new ConferenciaDePapel(cenario.dao));

    @Test
    void conferirNaoGrava() {
        ResultadoDaImportacaoDTO r = remoto.conferirInsumos(CSV);

        assertEquals(2, r.validas().size());
        assertTrue(gravadas.isEmpty());
    }

    @Test
    void administrativoImportaComOProprioIdParaOLog() {
        ResultadoDaImportacaoDTO r = remoto.importarInsumos(cenario.lucas.getIdFuncionario(), CSV);

        assertEquals(2, r.gravadas());
        assertEquals(List.of(cenario.lucas.getIdFuncionario()), quemGravou);
        assertEquals(List.of("Glucose de milho", "Corante vermelho"), gravadas.stream().map(LinhaDeInsumoDTO::nome).toList());
    }

    @Test
    void operacionalNaoImporta() {
        int jose = cenario.gravar("José", "jose", "senha-do-jose", Papel.OPERACIONAL).getIdFuncionario();

        assertEquals("Só um usuário Administrativo pode importar insumos.", assertThrows(RegraDeNegocioException.class,
                () -> remoto.importarInsumos(jose, CSV)).getMessage());
        assertTrue(gravadas.isEmpty());
    }

    @Test
    void insumoJaCadastradoImpedeAImportacaoInteira() {
        ResultadoDaImportacaoDTO r = remoto.importarInsumos(cenario.lucas.getIdFuncionario(),
                CSV + "Farinha de trigo;g;5000;0,0045;\n");

        assertEquals(0, r.gravadas());
        assertEquals("O insumo \"Farinha de trigo\" já está cadastrado.", r.erros().getFirst().mensagem());
        assertTrue(gravadas.isEmpty());
    }
}

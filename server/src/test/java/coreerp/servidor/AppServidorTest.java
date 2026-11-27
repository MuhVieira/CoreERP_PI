package coreerp.servidor;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AppServidorTest {

    @Test
    void oArquivoDeParametrosVemDaOpcaoDeLinhaDeComando() {
        Map<String, String> propriedades = Map.of(AppServidor.PROPRIEDADE_PARAMETROS, "  /srv/coreerp/parametros.properties ",
                "user.home", "/home/loja");

        assertEquals(Path.of("/srv/coreerp/parametros.properties"), AppServidor.arquivoDeParametros(propriedades::get));
    }

    @Test
    void semAOpcaoOArquivoFicaNaPastaDoUsuario() {
        Map<String, String> propriedades = Map.of(AppServidor.PROPRIEDADE_PARAMETROS, " ", "user.home", "/home/loja");

        assertEquals(Path.of("/home/loja", ".coreerp", "parametros.properties"),
                AppServidor.arquivoDeParametros(propriedades::get));
    }
}

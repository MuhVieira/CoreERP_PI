package coreerp.servidor;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.LocalTime;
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

    @Test
    void pastaDasCopiasPelaOpcaoOuNaPastaDoUsuario() {
        assertEquals(Path.of("/mnt/copias"), AppServidor.pastaDasCopias(
                Map.of(AppServidor.PROPRIEDADE_COPIAS, "/mnt/copias", "user.home", "/home/loja")::get));
        assertEquals(Path.of("/home/loja", "CoreERP", "copias"),
                AppServidor.pastaDasCopias(Map.of("user.home", "/home/loja")::get));
    }

    @Test
    void horaDaCopiaPelaOpcaoOuAsDuasDaManha() {
        assertEquals(LocalTime.of(23, 30),
                AppServidor.horaDaCopia(Map.of(AppServidor.PROPRIEDADE_HORA_DA_COPIA, "23:30")::get));
        assertEquals(LocalTime.of(2, 0), AppServidor.horaDaCopia(Map.<String, String>of()::get));
        assertEquals(LocalTime.of(2, 0),
                AppServidor.horaDaCopia(Map.of(AppServidor.PROPRIEDADE_HORA_DA_COPIA, "meia-noite")::get));
    }
}

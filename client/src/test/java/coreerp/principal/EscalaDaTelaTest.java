package coreerp.principal;

import org.junit.jupiter.api.Test;

import java.awt.Dimension;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EscalaDaTelaTest {

    @Test
    void telaDeAltaResolucaoSemEscalaDoSistemaAmpliaPeloMaiorInteiroQueCabe() {
        assertEquals(2, EscalaDaTela.escolherEscala(null, 1.0, 3840, 2400));
        assertEquals(2, EscalaDaTela.escolherEscala(null, 1.0, 3840, 2160));
        assertEquals(2, EscalaDaTela.escolherEscala(null, 1.0, 2880, 1800));
        assertEquals(3, EscalaDaTela.escolherEscala(null, 1.0, 5120, 2880));
    }

    @Test
    void telaComumNaoAmplia() {
        assertEquals(1, EscalaDaTela.escolherEscala(null, 1.0, 1920, 1080));
        assertEquals(1, EscalaDaTela.escolherEscala(null, 1.0, 2560, 1440));
        assertEquals(1, EscalaDaTela.escolherEscala(null, 1.0, 2720, 1536));
        assertEquals(1, EscalaDaTela.escolherEscala(null, 1.0, 1366, 768));
    }

    @Test
    void quandoOSistemaJaAmpliaOJavaSegueOSistema() {
        assertEquals(1, EscalaDaTela.escolherEscala(null, 1.5, 3840, 2400));
    }

    @Test
    void oZoomDigitadoVenceQuandoEhUmInteiroValido() {
        assertEquals(2, EscalaDaTela.escolherEscala("2", 1.0, 1920, 1080));
        assertEquals(1, EscalaDaTela.escolherEscala(" 1 ", 1.0, 3840, 2400));
        assertEquals(2, EscalaDaTela.escolherEscala("1.5", 1.0, 3840, 2400));
        assertEquals(2, EscalaDaTela.escolherEscala("9", 1.0, 3840, 2400));
        assertEquals(1, EscalaDaTela.escolherEscala("abc", 1.0, 1920, 1080));
    }

    @Test
    void aJanelaAbreNoTamanhoDoDesignOuNaAreaLivre() {
        assertEquals(new Dimension(1440, 900), EscalaDaTela.tamanhoDaJanela(1920, 1160));
        assertEquals(new Dimension(1366, 728), EscalaDaTela.tamanhoDaJanela(1366, 728));
    }

    @Test
    void oComandoRepeteAsOpcoesEPassaAEscala() {
        List<String> comando = EscalaDaTela.comandoAmpliado("/jdk/bin/java", List.of("-Dcoreerp.servidor=192.168.0.10"),
                "a.jar:b.jar", "coreerp.principal.AppCliente", new String[]{"x"}, 2);

        assertEquals(List.of("/jdk/bin/java", "-Dcoreerp.servidor=192.168.0.10", "-Dsun.java2d.uiScale=2",
                "-cp", "a.jar:b.jar", "coreerp.principal.AppCliente", "x"), comando);
    }

    @Test
    void comODepuradorLigadoNaoReabre() {
        assertTrue(EscalaDaTela.emDepuracao(List.of("-agentlib:jdwp=transport=dt_socket,address=5005")));
        assertFalse(EscalaDaTela.emDepuracao(List.of("-Dcoreerp.servidor=localhost")));
    }
}

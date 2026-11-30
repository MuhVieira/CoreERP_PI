package coreerp.configuracao;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TelaConfiguracoesTest {

    @Test
    void oPercentualDoSinalApareceSemCasasQuandoNaoPrecisa() {
        assertEquals("50%", TelaConfiguracoes.textoDoPercentual(new BigDecimal("50")));
        assertEquals("40,5%", TelaConfiguracoes.textoDoPercentual(new BigDecimal("40.5")));
        assertEquals("33,25%", TelaConfiguracoes.textoDoPercentual(new BigDecimal("33.25")));
        assertEquals("0%", TelaConfiguracoes.textoDoPercentual(new BigDecimal("0.00")));
    }

    @Test
    void oAtalhoMarcadoSegueOPercentualDoServidor() {
        assertEquals("30%", TelaConfiguracoes.rotuloDoAtalho(new BigDecimal("30")));
        assertEquals("Integral", TelaConfiguracoes.rotuloDoAtalho(new BigDecimal("100.00")));
        assertEquals("35%", TelaConfiguracoes.rotuloDoAtalho(new BigDecimal("35")));
    }

    @Test
    void osBotoesDeMaisEMenosNaoPassamDeZeroNemDeCem() {
        assertEquals(BigDecimal.ZERO, TelaConfiguracoes.limitarPercentual(new BigDecimal("-5")));
        assertEquals(new BigDecimal("100"), TelaConfiguracoes.limitarPercentual(new BigDecimal("105")));
        assertEquals(new BigDecimal("45"), TelaConfiguracoes.limitarPercentual(new BigDecimal("45")));
    }

    @Test
    void oValorDaGrandeEncomendaApareceComoNoCampo() {
        assertEquals("0,00", TelaConfiguracoes.textoDoValor(new BigDecimal("0.00")));
        assertEquals("1.500,00", TelaConfiguracoes.textoDoValor(new BigDecimal("1500")));
    }

    @Test
    void valorETaxaDigitadosComoALojaEscreve() {
        assertEquals(new BigDecimal("1500.00"), TelaConfiguracoes.lerValorDigitado("1.500,00"));
        assertEquals(new BigDecimal("3.15"), TelaConfiguracoes.lerValorDigitado(" 3,15% "));
        assertEquals(new BigDecimal("300"), TelaConfiguracoes.lerValorDigitado("R$ 300"));
        assertNull(TelaConfiguracoes.lerValorDigitado(""));
        assertNull(TelaConfiguracoes.lerValorDigitado("três"));
    }
}

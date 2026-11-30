package coreerp.estoque;

import coreerp.importacao.ErroDeImportacaoDTO;
import coreerp.importacao.LinhaDeInsumoDTO;
import coreerp.importacao.ResultadoDaImportacaoDTO;
import coreerp.insumo.InsumoDTO;
import coreerp.insumo.MovimentacaoDTO;
import coreerp.insumo.NovoInsumoDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TelaEstoqueTest {

    private static InsumoDTO insumo(String saldo, String minimo, String consumo, LocalDate validade) {
        return new InsumoDTO(5, "Ovos", "un", new BigDecimal(saldo), new BigDecimal(minimo), new BigDecimal("0.90"),
                validade, new BigDecimal(consumo), 2, null);
    }

    @Test
    void situacaoDepoisDoConsumoPrevisto() {
        assertEquals(TelaEstoque.RUPTURA, TelaEstoque.situacao(insumo("10", "30", "12", null)));
        assertEquals(TelaEstoque.ACABANDO, TelaEstoque.situacao(insumo("40", "30", "12", null)));
        assertEquals(TelaEstoque.OK, TelaEstoque.situacao(insumo("94", "30", "12", null)));
    }

    @Test
    void validadeEmAte7DiasContaOQueJaVenceu() {
        LocalDate hoje = LocalDate.of(2026, 11, 30);

        assertTrue(TelaEstoque.venceEmAte7Dias(insumo("1", "0", "0", LocalDate.of(2026, 11, 20)), hoje));
        assertTrue(TelaEstoque.venceEmAte7Dias(insumo("1", "0", "0", LocalDate.of(2026, 12, 5)), hoje));
        assertFalse(TelaEstoque.venceEmAte7Dias(insumo("1", "0", "0", LocalDate.of(2027, 1, 20)), hoje));
        assertFalse(TelaEstoque.venceEmAte7Dias(insumo("1", "0", "0", null), hoje));
    }

    @Test
    void custoComAsCasasQueImportam() {
        assertEquals("R$ 0,0045/g", TelaEstoque.custoPorUnidade(new BigDecimal("0.0045"), "g"));
        assertEquals("R$ 3,50/un", TelaEstoque.custoPorUnidade(new BigDecimal("3.5000"), "un"));
    }

    @Test
    void leNumerosNoJeitoBrasileiro() {
        assertEquals(new BigDecimal("1500"), TelaEstoque.lerNumero("1.500"));
        assertEquals(new BigDecimal("2.5"), TelaEstoque.lerNumero("2,5"));
        assertEquals(new BigDecimal("1234.50"), TelaEstoque.lerNumero("1.234,50"));
        assertNull(TelaEstoque.lerNumero("0"));
        assertNull(TelaEstoque.lerNumero("abc"));
        assertNull(TelaEstoque.lerNumero(" "));
    }

    @Test
    void origemDeCadaMovimentacao() {
        LocalDateTime quando = LocalDateTime.of(2026, 11, 30, 9, 0);
        assertArrayEquals(new String[]{"Pedido #8", "baixa pela ficha (RN03)"}, TelaEstoque.origem(new MovimentacaoDTO(
                1, quando, "Ovos", "un", "SAIDA_PRODUCAO", BigDecimal.TEN, 8, null, null, null)));
        assertArrayEquals(new String[]{"Granja Ovos do Sol", "compra"}, TelaEstoque.origem(new MovimentacaoDTO(
                2, quando, "Ovos", "un", "ENTRADA_COMPRA", BigDecimal.TEN, null, "Granja Ovos do Sol", null, "José")));
        assertArrayEquals(new String[]{"Motivo: estragou", "perda"}, TelaEstoque.origem(new MovimentacaoDTO(
                3, quando, "Ovos", "un", "PERDA", BigDecimal.ONE, null, null, "estragou", "José")));
        assertEquals("Ajuste", TelaEstoque.rotuloDoTipo("AJUSTE_SAIDA"));
    }

    @Test
    void resumoDaConferenciaComOsErrosPorLinha() {
        ResultadoDaImportacaoDTO r = new ResultadoDaImportacaoDTO(
                List.of(new LinhaDeInsumoDTO(2, "Glucose", "g", BigDecimal.ZERO, BigDecimal.ONE, null)),
                List.of(new ErroDeImportacaoDTO(3, "Falta o custo unitário.")), 0);

        assertEquals("1 insumo certo: Glucose.\n\n1 erro (a importação é tudo ou nada: corrija e tente de novo):"
                + "\nLinha 3: Falta o custo unitário.", TelaEstoque.resumoDaConferencia(r));
    }

    @Test
    void leOCsvDoExcelNoWindowsSemEstragarOsAcentos(@TempDir Path pasta) throws IOException {
        Path arquivo = pasta.resolve("insumos.csv");
        Files.writeString(arquivo, "Açúcar;g", Charset.forName("windows-1252"));

        assertEquals("Açúcar;g", TelaEstoque.lerArquivo(arquivo));
    }

    @Test
    void cadastroDoInsumoCertoViraONovoInsumo() {
        TelaEstoque.LeituraDoInsumo leitura = TelaEstoque.lerInsumo(" Leite condensado ", " g ", "1.200", "0,0185",
                "01/03/2027");

        assertNull(leitura.erro());
        assertEquals(new NovoInsumoDTO("Leite condensado", "g", new BigDecimal("1200"), new BigDecimal("0.0185"),
                LocalDate.of(2027, 3, 1)), leitura.insumo());
        assertEquals(BigDecimal.ZERO, TelaEstoque.lerInsumo("Sal", "g", "", "0", "").insumo().estoqueMinimo());
    }

    @Test
    void cadastroDoInsumoComProblemaDizOQueCorrigir() {
        assertEquals("Preencha o nome do insumo.", TelaEstoque.lerInsumo(" ", "g", "1", "1", "").erro());
        assertEquals("Preencha a unidade de medida (g, ml, kg, l ou un).",
                TelaEstoque.lerInsumo("Sal", "", "1", "1", "").erro());
        assertEquals("Digite o custo de uma unidade, zero ou mais (ex.: 0,0185).",
                TelaEstoque.lerInsumo("Sal", "g", "1", "abc", "").erro());
        assertEquals("A validade 31/02/2027 não é uma data: use dd/mm/aaaa.",
                TelaEstoque.lerInsumo("Sal", "g", "1", "1", "31/02/2027").erro());
    }
}

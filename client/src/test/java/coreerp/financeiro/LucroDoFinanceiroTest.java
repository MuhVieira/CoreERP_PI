package coreerp.financeiro;

import coreerp.relatorio.TipoDeRelatorio;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LucroDoFinanceiroTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 3, 15);

    @Test
    void esteMesVaiDoDia1AteHoje() {
        assertEquals(new TelaFinanceiro.Periodo(LocalDate.of(2026, 3, 1), HOJE), TelaFinanceiro.periodo("Este mês", HOJE));
    }

    @Test
    void mesPassadoEOMesInteiro() {
        assertEquals(new TelaFinanceiro.Periodo(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28)),
                TelaFinanceiro.periodo("Mês passado", HOJE));
    }

    @Test
    void ultimos90DiasContamHoje() {
        assertEquals(new TelaFinanceiro.Periodo(LocalDate.of(2025, 12, 16), HOJE),
                TelaFinanceiro.periodo("Últimos 90 dias", HOJE));
    }

    @Test
    void nomeDoArquivoTemORelatorioEOPeriodo() {
        assertEquals("margem-por-pedido_2026-03-01_a_2026-03-15.csv", TelaFinanceiro.nomeDoArquivo(
                TipoDeRelatorio.MARGEM_POR_PEDIDO, TelaFinanceiro.periodo("Este mês", HOJE)));
    }

    @Test
    void extensaoCsvEntraSoQuandoFalta() {
        assertEquals(Path.of("/tmp/vendas.csv"), TelaFinanceiro.comExtensaoCsv(Path.of("/tmp/vendas")));
        assertEquals(Path.of("/tmp/vendas.CSV"), TelaFinanceiro.comExtensaoCsv(Path.of("/tmp/vendas.CSV")));
    }
}

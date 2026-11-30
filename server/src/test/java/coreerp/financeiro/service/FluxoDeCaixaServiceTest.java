package coreerp.financeiro.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.financeiro.CategoriaDespesa;
import coreerp.financeiro.FluxoDeCaixaDTO;
import coreerp.financeiro.SemanaDoFluxoDTO;
import coreerp.financeiro.dao.ContaPagarEmMemoriaDAO;
import coreerp.financeiro.dao.ContaReceberEmMemoriaDAO;
import coreerp.financeiro.model.ContaPagar;
import coreerp.financeiro.model.ContaReceber;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Hoje é quarta, 18/11/2026. O período testado vai de segunda 09/11 a domingo 29/11 (3 semanas).
 */
class FluxoDeCaixaServiceTest {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final LocalDate HOJE = LocalDate.of(2026, 11, 18);
    private static final LocalDate INICIO = LocalDate.of(2026, 11, 9);
    private static final LocalDate FIM = LocalDate.of(2026, 11, 29);

    private ContaPagarEmMemoriaDAO pagarDAO;
    private ContaReceberEmMemoriaDAO receberDAO;
    private FluxoDeCaixaService fluxo;

    @BeforeEach
    void prepararDados() {
        pagarDAO = new ContaPagarEmMemoriaDAO();
        receberDAO = new ContaReceberEmMemoriaDAO();
        fluxo = new FluxoDeCaixaService(pagarDAO, receberDAO, relogioEm(HOJE),
                new BigDecimal("5000.00"), new BigDecimal("3000.00"));
    }

    private static Clock relogioEm(LocalDate dia) {
        return Clock.fixed(dia.atStartOfDay(FUSO).toInstant(), FUSO);
    }

    /** Lança uma conta a pagar e, se {@code pagaEm} não for nulo, paga nesse dia. */
    private void contaPagar(String valor, LocalDate vencimento, LocalDate pagaEm) {
        ContaPagar conta = new ContaPagar("Conta", null, CategoriaDespesa.OUTRAS, new BigDecimal(valor), vencimento);
        pagarDAO.salvar(conta, null);
        if (pagaEm != null) {
            conta.pagar(pagaEm, "Pix");
        }
    }

    /** Cria uma conta a receber e, se {@code recebidoEm} não for nulo, recebe {@code recebido} nesse dia. */
    private void contaReceber(String total, LocalDate vencimento, String recebido, LocalDate recebidoEm) {
        ContaReceber conta = new ContaReceber(null, "Cliente", "Pedido", new BigDecimal(total), vencimento);
        receberDAO.salvar(conta);
        if (recebidoEm != null) {
            conta.receber(new BigDecimal(recebido), recebidoEm, "Pix");
        }
    }

    @Test
    void semContasOSaldoEhOSaldoInicial() {
        FluxoDeCaixaDTO r = fluxo.calcular(INICIO, FIM);

        assertEquals(3, r.semanas().size());
        assertEquals(new BigDecimal("5000.00"), r.saldoHoje());
        assertEquals(0, r.entradasPrevistas().signum());
        assertEquals(new BigDecimal("5000.00"), r.menorSaldoPrevisto());
        assertFalse(r.ficaAbaixoDaReserva());
    }

    @Test
    void semanasSaoMarcadasComoRealizadaEmAndamentoEPrevista() {
        FluxoDeCaixaDTO r = fluxo.calcular(INICIO, FIM);

        assertEquals(SemanaDoFluxoDTO.Andamento.REALIZADA, r.semanas().get(0).andamento());
        assertEquals(SemanaDoFluxoDTO.Andamento.EM_ANDAMENTO, r.semanas().get(1).andamento());
        assertEquals(SemanaDoFluxoDTO.Andamento.PREVISTA, r.semanas().get(2).andamento());
        assertEquals(LocalDate.of(2026, 11, 16), r.semanas().get(1).inicio());
        assertEquals(LocalDate.of(2026, 11, 22), r.semanas().get(1).fim());
    }

    @Test
    void realizadoEntraNoDiaEmQueAconteceu() {
        contaPagar("1200.00", LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 10));
        contaReceber("800.00", LocalDate.of(2026, 11, 12), "800.00", LocalDate.of(2026, 11, 11));

        FluxoDeCaixaDTO r = fluxo.calcular(INICIO, FIM);
        SemanaDoFluxoDTO primeira = r.semanas().get(0);

        assertEquals(new BigDecimal("800.00"), primeira.entradas());
        assertEquals(new BigDecimal("1200.00"), primeira.saidas());
        assertEquals(new BigDecimal("4600.00"), primeira.saldoNoFim());
        assertEquals(new BigDecimal("3800.00"), primeira.menorSaldo());
        assertEquals(LocalDate.of(2026, 11, 10), primeira.diaMenorSaldo());
        assertEquals(new BigDecimal("4600.00"), r.saldoHoje());
    }

    @Test
    void pendentesEntramComoPrevistoNoVencimento() {
        contaPagar("2800.00", LocalDate.of(2026, 11, 20), null);
        contaReceber("1800.00", LocalDate.of(2026, 11, 25), "900.00", HOJE);

        FluxoDeCaixaDTO r = fluxo.calcular(INICIO, FIM);

        // Hoje: 5000 + 900 (sinal recebido hoje)
        assertEquals(new BigDecimal("5900.00"), r.saldoHoje());
        assertEquals(new BigDecimal("900.00"), r.entradasPrevistas());
        assertEquals(new BigDecimal("2800.00"), r.saidasPrevistas());
        // Dia 20: 5900 − 2800 = 3100; dia 25: 3100 + 900 = 4000
        assertEquals(new BigDecimal("3100.00"), r.menorSaldoPrevisto());
        assertEquals(LocalDate.of(2026, 11, 20), r.diaMenorSaldo());
        assertEquals(new BigDecimal("4000.00"), r.semanas().get(2).saldoNoFim());
    }

    @Test
    void contaAtrasadaEntraComoPrevistaParaHoje() {
        contaPagar("2500.00", LocalDate.of(2026, 11, 10), null);

        FluxoDeCaixaDTO r = fluxo.calcular(INICIO, FIM);

        assertEquals(new BigDecimal("5000.00"), r.saldoHoje());
        assertEquals(0, r.semanas().get(0).saidas().signum());
        assertEquals(new BigDecimal("2500.00"), r.semanas().get(1).saidas());
        assertEquals(new BigDecimal("2500.00"), r.menorSaldoPrevisto());
        assertEquals(HOJE, r.diaMenorSaldo());
        assertTrue(r.ficaAbaixoDaReserva());
    }

    @Test
    void contaCanceladaNaoEntra() {
        ContaPagar conta = new ContaPagar("Conta", null, CategoriaDespesa.OUTRAS, new BigDecimal("999.00"), HOJE);
        pagarDAO.salvar(conta, null);
        conta.cancelar("Lançada errado");

        FluxoDeCaixaDTO r = fluxo.calcular(INICIO, FIM);

        assertEquals(0, r.saidasPrevistas().signum());
        assertEquals(new BigDecimal("5000.00"), r.menorSaldoPrevisto());
    }

    @Test
    void movimentosAntesDoInicioEntramNoSaldoDeAbertura() {
        contaPagar("1000.00", LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 2));

        FluxoDeCaixaDTO r = fluxo.calcular(INICIO, FIM);

        assertEquals(0, r.semanas().get(0).saidas().signum());
        assertEquals(new BigDecimal("4000.00"), r.semanas().get(0).saldoNoFim());
    }

    @Test
    void periodoInvalidoDaErro() {
        assertThrows(RegraDeNegocioException.class, () -> fluxo.calcular(null, FIM));
        assertThrows(RegraDeNegocioException.class, () -> fluxo.calcular(FIM, INICIO));
        assertThrows(RegraDeNegocioException.class, () -> fluxo.calcular(INICIO, INICIO.plusYears(2)));
    }

    @Test
    void ultimaSemanaPodeSerMaisCurta() {
        FluxoDeCaixaDTO r = fluxo.calcular(INICIO, LocalDate.of(2026, 11, 18));

        assertEquals(2, r.semanas().size());
        assertEquals(LocalDate.of(2026, 11, 16), r.semanas().get(1).inicio());
        assertEquals(LocalDate.of(2026, 11, 18), r.semanas().get(1).fim());
    }
}

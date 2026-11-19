package coreerp.financeiro.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.financeiro.CategoriaDespesa;
import coreerp.financeiro.SituacaoConta;
import coreerp.financeiro.dao.ContaPagarEmMemoriaDAO;
import coreerp.financeiro.model.ContaPagar;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

class ContaPagarServiceTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 11, 18);

    private ContaPagarService service;

    @BeforeEach
    void prepararDados() {
        Clock relogio = Clock.fixed(HOJE.atStartOfDay(ZoneId.of("America/Sao_Paulo")).toInstant(),
                ZoneId.of("America/Sao_Paulo"));
        service = new ContaPagarService(new ContaPagarEmMemoriaDAO(), relogio);
    }

    private ContaPagar energia() {
        return service.lancar("Energia · outubro", "Enel", CategoriaDespesa.ENERGIA,
                new BigDecimal("650.00"), HOJE.plusDays(5), null);
    }

    @Test
    void lancarDespesaValidaGuardaPendenteComId() {
        ContaPagar conta = energia();

        assertEquals(1, conta.getId());
        assertEquals(SituacaoConta.PENDENTE, conta.getSituacao());
        assertEquals(1, service.listarTodas().size());
    }

    @Test
    void despesaSemCategoriaFicaComoSemCategoria() {
        ContaPagar conta = service.lancar("Embalagens Festa Mais", null, null,
                new BigDecimal("312.00"), HOJE, null);

        assertEquals(CategoriaDespesa.SEM_CATEGORIA, conta.getCategoria());
        assertNull(conta.getFavorecido());
    }

    @Test
    void descricaoVaziaDaErro() {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> service.lancar("   ", "Enel", CategoriaDespesa.ENERGIA, new BigDecimal("10"), HOJE, null));
        assertEquals("Informe a descrição da despesa.", erro.getMessage());
        assertEquals(0, service.listarTodas().size());
    }

    @Test
    void valorZeroOuNegativoDaErro() {
        assertThrows(RegraDeNegocioException.class,
                () -> service.lancar("Gás", null, CategoriaDespesa.GAS, BigDecimal.ZERO, HOJE, null));
        assertThrows(RegraDeNegocioException.class,
                () -> service.lancar("Gás", null, CategoriaDespesa.GAS, new BigDecimal("-1"), HOJE, null));
        assertThrows(RegraDeNegocioException.class,
                () -> service.lancar("Gás", null, CategoriaDespesa.GAS, null, HOJE, null));
    }

    @Test
    void semVencimentoDaErro() {
        assertThrows(RegraDeNegocioException.class,
                () -> service.lancar("Gás", null, CategoriaDespesa.GAS, new BigDecimal("240"), null, null));
    }

    @Test
    void pagarMarcaComoPagaHojeComAForma() {
        ContaPagar conta = energia();

        service.pagar(conta.getId(), "Pix");

        assertEquals(SituacaoConta.PAGA, conta.getSituacao());
        assertEquals(HOJE, conta.getPagaEm());
        assertEquals("Pix", conta.getFormaPagamento());
    }

    @Test
    void pagarDuasVezesDaErro() {
        ContaPagar conta = energia();
        service.pagar(conta.getId(), "Pix");

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> service.pagar(conta.getId(), "Boleto"));
        assertEquals("Esta conta já está paga.", erro.getMessage());
        assertEquals("Pix", conta.getFormaPagamento());
    }

    @Test
    void pagarSemFormaDaErro() {
        ContaPagar conta = energia();

        assertThrows(RegraDeNegocioException.class, () -> service.pagar(conta.getId(), " "));
        assertEquals(SituacaoConta.PENDENTE, conta.getSituacao());
    }

    @Test
    void contaQueNaoExisteDaErro() {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> service.pagar(99, "Pix"));
        assertEquals("A conta a pagar 99 não foi encontrada.", erro.getMessage());
    }

    @Test
    void cancelarGuardaOMotivoENaoApagaAConta() {
        ContaPagar conta = energia();

        service.cancelar(conta.getId(), "Lançada em dobro");

        assertEquals(SituacaoConta.CANCELADA, conta.getSituacao());
        assertEquals("Lançada em dobro", conta.getMotivoCancelamento());
        assertEquals(1, service.listarTodas().size());
    }

    @Test
    void cancelarSemMotivoOuContaPagaDaErro() {
        ContaPagar conta = energia();
        assertThrows(RegraDeNegocioException.class, () -> service.cancelar(conta.getId(), ""));

        service.pagar(conta.getId(), "Pix");
        assertThrows(RegraDeNegocioException.class, () -> service.cancelar(conta.getId(), "Lançada em dobro"));
        assertEquals(SituacaoConta.PAGA, conta.getSituacao());
    }

    @Test
    void contaVencidaEPendenteFicaAtrasada() {
        ContaPagar agua = service.lancar("Água · setembro", "Sabesp", CategoriaDespesa.AGUA,
                new BigDecimal("180.00"), HOJE.minusDays(4), null);

        assertEquals(SituacaoConta.ATRASADA, agua.situacaoEm(HOJE));
        assertEquals(SituacaoConta.PENDENTE, energia().situacaoEm(HOJE));
    }
}

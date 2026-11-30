package coreerp.financeiro.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.financeiro.CategoriaDespesa;
import coreerp.financeiro.SituacaoConta;
import coreerp.financeiro.dao.ContaPagarEmMemoriaDAO;
import coreerp.usuario.service.CenarioDeUsuarios;
import coreerp.financeiro.model.ContaPagar;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

class ContaPagarServiceTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 11, 18);

    private ContaPagarService service;
    private ContaPagarEmMemoriaDAO dao;
    private long lucas;

    @BeforeEach
    void prepararDados() {
        Clock relogio = Clock.fixed(HOJE.atStartOfDay(ZoneId.of("America/Sao_Paulo")).toInstant(),
                ZoneId.of("America/Sao_Paulo"));
        CenarioDeUsuarios usuarios = new CenarioDeUsuarios();
        usuarios.dao.adicionarSetor("Produção");
        usuarios.dao.adicionarSetor("Entrega");
        usuarios.dao.adicionarSetor("Estoque");
        lucas = usuarios.lucas.getIdFuncionario();
        dao = new ContaPagarEmMemoriaDAO();
        service = new ContaPagarService(dao, usuarios.dao, relogio);
    }

    private ContaPagar energia() {
        return service.lancar(lucas, "Energia · outubro", "Enel", CategoriaDespesa.ENERGIA,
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
        ContaPagar conta = service.lancar(lucas, "Embalagens Festa Mais", null, null,
                new BigDecimal("312.00"), HOJE, null);

        assertEquals(CategoriaDespesa.SEM_CATEGORIA, conta.getCategoria());
        assertNull(conta.getFavorecido());
    }

    @Test
    void descricaoVaziaDaErro() {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> service.lancar(lucas, "   ", "Enel", CategoriaDespesa.ENERGIA, new BigDecimal("10"), HOJE, null));
        assertEquals("Informe a descrição da despesa.", erro.getMessage());
        assertEquals(0, service.listarTodas().size());
    }

    @Test
    void valorZeroOuNegativoDaErro() {
        assertThrows(RegraDeNegocioException.class,
                () -> service.lancar(lucas, "Gás", null, CategoriaDespesa.GAS, BigDecimal.ZERO, HOJE, null));
        assertThrows(RegraDeNegocioException.class,
                () -> service.lancar(lucas, "Gás", null, CategoriaDespesa.GAS, new BigDecimal("-1"), HOJE, null));
        assertThrows(RegraDeNegocioException.class,
                () -> service.lancar(lucas, "Gás", null, CategoriaDespesa.GAS, null, HOJE, null));
    }

    @Test
    void semVencimentoDaErro() {
        assertThrows(RegraDeNegocioException.class,
                () -> service.lancar(lucas, "Gás", null, CategoriaDespesa.GAS, new BigDecimal("240"), null, null));
    }

    @Test
    void pagarMarcaComoPagaHojeComAForma() {
        ContaPagar conta = energia();

        service.pagar(lucas, conta.getId(), "Pix");

        assertEquals(SituacaoConta.PAGA, conta.getSituacao());
        assertEquals(HOJE, conta.getPagaEm());
        assertEquals("Pix", conta.getFormaPagamento());
    }

    @Test
    void pagarDuasVezesDaErro() {
        ContaPagar conta = energia();
        service.pagar(lucas, conta.getId(), "Pix");

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> service.pagar(lucas, conta.getId(), "Boleto"));
        assertEquals("Esta conta já está paga.", erro.getMessage());
        assertEquals("Pix", conta.getFormaPagamento());
    }

    @Test
    void pagarSemFormaDaErro() {
        ContaPagar conta = energia();

        assertThrows(RegraDeNegocioException.class, () -> service.pagar(lucas, conta.getId(), " "));
        assertEquals(SituacaoConta.PENDENTE, conta.getSituacao());
    }

    @Test
    void contaQueNaoExisteDaErro() {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> service.pagar(lucas, 99, "Pix"));
        assertEquals("A conta a pagar 99 não foi encontrada.", erro.getMessage());
    }

    @Test
    void cancelarGuardaOMotivoENaoApagaAConta() {
        ContaPagar conta = energia();

        service.cancelar(lucas, conta.getId(), "Lançada em dobro");

        assertEquals(SituacaoConta.CANCELADA, conta.getSituacao());
        assertEquals("Lançada em dobro", conta.getMotivoCancelamento());
        assertEquals(1, service.listarTodas().size());
    }

    @Test
    void cancelarSemMotivoOuContaPagaDaErro() {
        ContaPagar conta = energia();
        assertThrows(RegraDeNegocioException.class, () -> service.cancelar(lucas, conta.getId(), ""));

        service.pagar(lucas, conta.getId(), "Pix");
        assertThrows(RegraDeNegocioException.class, () -> service.cancelar(lucas, conta.getId(), "Lançada em dobro"));
        assertEquals(SituacaoConta.PAGA, conta.getSituacao());
    }

    @Test
    void contaVencidaEPendenteFicaAtrasada() {
        ContaPagar agua = service.lancar(lucas, "Água · setembro", "Sabesp", CategoriaDespesa.AGUA,
                new BigDecimal("180.00"), HOJE.minusDays(4), null);

        assertEquals(SituacaoConta.ATRASADA, agua.situacaoEm(HOJE));
        assertEquals(SituacaoConta.PENDENTE, energia().situacaoEm(HOJE));
    }

    @Test
    void cadaMudancaDaDespesaVaiParaOLogComQuemFezEOSetorVemDaCategoria() {
        ContaPagar gas = service.lancar(lucas, "Gás de cozinha", null, CategoriaDespesa.GAS,
                new BigDecimal("185.00"), HOJE, null);
        ContaPagar aluguel = service.lancar(lucas, "Aluguel", null, CategoriaDespesa.ALUGUEL,
                new BigDecimal("2400.00"), HOJE, null);
        service.pagar(lucas, gas.getId(), "Dinheiro");
        service.cancelar(lucas, aluguel.getId(), "lançado em dobro");

        assertEquals(List.of("Lançou a despesa Gás de cozinha de R$ 185.00", "Lançou a despesa Aluguel de R$ 2400.00",
                "Alteração de status de despesa para PAGA: Gás de cozinha",
                "Alteração de status de despesa para CANCELADA: Aluguel (lançado em dobro)"),
                dao.registros().stream().map(r -> r.getAcaoRealizada()).toList());
        assertEquals("despesa", dao.registros().get(0).getTabelaAfetada());
        assertEquals(lucas, dao.registros().get(0).getFuncionario().getIdFuncionario());
        assertEquals(3, gas.getIdSetor());
        assertEquals(1, aluguel.getIdSetor());
        assertEquals("Entrega", ContaPagarService.nomeDoSetor(CategoriaDespesa.ENTREGAS));
        assertEquals("Estoque", ContaPagarService.nomeDoSetor(CategoriaDespesa.EMBALAGENS));
    }

    @Test
    void usuarioQueNaoExisteEDescricaoLongaSaoRecusados() {
        assertEquals("O usuário #99 não foi encontrado.", assertThrows(RegraDeNegocioException.class,
                () -> service.lancar(99, "Gás", null, CategoriaDespesa.GAS, BigDecimal.TEN, HOJE, null)).getMessage());
        assertEquals("A descrição da despesa pode ter até 50 letras.", assertThrows(RegraDeNegocioException.class,
                () -> service.lancar(lucas, "x".repeat(51), null, null, BigDecimal.TEN, HOJE, null)).getMessage());
    }

    @Test
    void pagoNoPeriodoSomaSoAsContasPagasDentroDasDatas() {
        ContaPagar gas = service.lancar(lucas, "Gás", null, CategoriaDespesa.GAS, new BigDecimal("185.00"), HOJE, null);
        service.lancar(lucas, "Água", null, CategoriaDespesa.AGUA, new BigDecimal("90.00"), HOJE, null);
        service.pagar(lucas, gas.getId(), "Pix");

        assertEquals(new BigDecimal("185.00"), service.pagoNoPeriodo(HOJE.minusDays(1), HOJE));
        assertEquals(BigDecimal.ZERO, service.pagoNoPeriodo(HOJE.plusDays(1), HOJE.plusDays(5)));
    }
}

package coreerp.financeiro.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.financeiro.SituacaoConta;
import coreerp.financeiro.dao.ContaReceberEmMemoriaDAO;
import coreerp.financeiro.model.ContaReceber;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

class ContaReceberServiceTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 11, 18);

    private ContaReceberService service;

    @BeforeEach
    void prepararDados() {
        Clock relogio = Clock.fixed(HOJE.atStartOfDay(ZoneId.of("America/Sao_Paulo")).toInstant(),
                ZoneId.of("America/Sao_Paulo"));
        service = new ContaReceberService(new ContaReceberEmMemoriaDAO(), relogio);
    }

    private ContaReceber pedido1043() {
        return service.gerarParaPedido(1043, "Patrícia Oliveira", "Bolo de casamento",
                new BigDecimal("1800.00"), HOJE.plusDays(4));
    }

    @Test
    void gerarParaPedidoCriaContaPendente() {
        ContaReceber conta = pedido1043();

        assertEquals(1, conta.getId());
        assertEquals(1043, conta.getIdPedido());
        assertEquals(new BigDecimal("1800.00"), conta.getSaldo());
        assertEquals(SituacaoConta.PENDENTE, conta.getSituacao());
    }

    @Test
    void pedidoSoTemUmaConta() {
        pedido1043();

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, this::pedido1043);
        assertEquals("O pedido #1043 já tem conta a receber.", erro.getMessage());
        assertEquals(1, service.listarTodas().size());
    }

    @Test
    void dadosInvalidosDaoErro() {
        assertThrows(RegraDeNegocioException.class,
                () -> service.gerarParaPedido(1, " ", "x", new BigDecimal("10"), HOJE));
        assertThrows(RegraDeNegocioException.class,
                () -> service.gerarParaPedido(1, "Ana", "x", BigDecimal.ZERO, HOJE));
        assertThrows(RegraDeNegocioException.class,
                () -> service.gerarParaPedido(1, "Ana", "x", new BigDecimal("10"), null));
        assertEquals(0, service.listarTodas().size());
    }

    @Test
    void recebimentoPelaTelaUsaADataDeHoje() {
        ContaReceber conta = pedido1043();

        service.registrarRecebimento(conta.getId(), new BigDecimal("900.00"), "Pix");

        assertEquals(new BigDecimal("900.00"), conta.getSaldo());
        assertEquals(HOJE, conta.getUltimoRecebimento().data());
    }

    @Test
    void recebimentoPeloPedidoQuitaAConta() {
        pedido1043();

        service.registrarRecebimentoDoPedido(1043, new BigDecimal("900.00"), "Pix");
        ContaReceber conta = service.registrarRecebimentoDoPedido(1043, new BigDecimal("900.00"), "Dinheiro");

        assertEquals(SituacaoConta.PAGA, conta.getSituacao());
        assertEquals(0, conta.getSaldo().signum());
    }

    @Test
    void recebimentoSemFormaOuDePedidoSemContaDaErro() {
        ContaReceber conta = pedido1043();

        assertThrows(RegraDeNegocioException.class,
                () -> service.registrarRecebimento(conta.getId(), new BigDecimal("10"), null));
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> service.registrarRecebimentoDoPedido(2000, new BigDecimal("10"), "Pix"));
        assertEquals("O pedido #2000 não tem conta a receber.", erro.getMessage());
    }

    @Test
    void cancelarDoPedidoExigeMotivo() {
        pedido1043();

        assertThrows(RegraDeNegocioException.class, () -> service.cancelarDoPedido(1043, " "));
        ContaReceber conta = service.cancelarDoPedido(1043, "Cliente desistiu");
        assertEquals(SituacaoConta.CANCELADA, conta.getSituacao());
    }
}

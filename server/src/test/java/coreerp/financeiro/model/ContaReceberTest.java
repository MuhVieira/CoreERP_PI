package coreerp.financeiro.model;

import coreerp.comum.RegraDeNegocioException;
import coreerp.financeiro.SituacaoConta;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ContaReceberTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 11, 18);

    private ContaReceber conta;

    @BeforeEach
    void prepararDados() {
        conta = new ContaReceber(1043, "Patrícia Oliveira", "Bolo de casamento",
                new BigDecimal("1800.00"), HOJE.plusDays(4));
    }

    @Test
    void contaNovaEstaPendenteComSaldoIgualAoTotal() {
        assertEquals(SituacaoConta.PENDENTE, conta.getSituacao());
        assertEquals(new BigDecimal("1800.00"), conta.getSaldo());
        assertEquals(BigDecimal.ZERO, conta.getValorRecebido());
        assertNull(conta.getUltimoRecebimento());
    }

    @Test
    void sinalDeMetadeDeixaOSaldoPendente() {
        conta.receber(new BigDecimal("900.00"), HOJE, "Pix");

        assertEquals(new BigDecimal("900.00"), conta.getValorRecebido());
        assertEquals(new BigDecimal("900.00"), conta.getSaldo());
        assertEquals(SituacaoConta.PENDENTE, conta.getSituacao());
        assertEquals("Pix", conta.getUltimoRecebimento().formaPagamento());
    }

    @Test
    void receberOSaldoInteiroQuitaAConta() {
        conta.receber(new BigDecimal("900.00"), HOJE, "Pix");
        conta.receber(new BigDecimal("900.00"), HOJE.plusDays(4), "Dinheiro");

        assertEquals(0, conta.getSaldo().signum());
        assertEquals(SituacaoConta.PAGA, conta.getSituacao());
        assertEquals(2, conta.getRecebimentos().size());
    }

    @Test
    void valorMaiorQueOSaldoDaErro() {
        conta.receber(new BigDecimal("1000.00"), HOJE, "Pix");

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> conta.receber(new BigDecimal("800.01"), HOJE, "Pix"));
        assertTrue(erro.getMessage().contains("maior que o saldo"));
        assertEquals(new BigDecimal("800.00"), conta.getSaldo());
    }

    @Test
    void valorZeroOuNegativoDaErro() {
        assertThrows(RegraDeNegocioException.class, () -> conta.receber(BigDecimal.ZERO, HOJE, "Pix"));
        assertThrows(RegraDeNegocioException.class, () -> conta.receber(new BigDecimal("-10"), HOJE, "Pix"));
        assertThrows(RegraDeNegocioException.class, () -> conta.receber(null, HOJE, "Pix"));
    }

    @Test
    void contaQuitadaNaoRecebeMais() {
        conta.receber(new BigDecimal("1800.00"), HOJE, "Pix");

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> conta.receber(new BigDecimal("1.00"), HOJE, "Pix"));
        assertEquals("Esta conta já foi recebida por inteiro.", erro.getMessage());
    }

    @Test
    void cancelarSemNadaRecebidoZeraOSaldo() {
        conta.cancelar("Cliente desistiu do pedido");

        assertEquals(SituacaoConta.CANCELADA, conta.getSituacao());
        assertEquals(0, conta.getSaldo().signum());
        assertEquals("Cliente desistiu do pedido", conta.getMotivoCancelamento());
        assertThrows(RegraDeNegocioException.class, () -> conta.receber(new BigDecimal("10"), HOJE, "Pix"));
    }

    @Test
    void naoCancelaContaComValorRecebido() {
        conta.receber(new BigDecimal("900.00"), HOJE, "Pix");

        assertThrows(RegraDeNegocioException.class, () -> conta.cancelar("Cliente desistiu"));
        assertEquals(SituacaoConta.PENDENTE, conta.getSituacao());
    }

    @Test
    void atrasadaQuandoPendenteEVencida() {
        assertFalse(conta.estaAtrasada(HOJE));
        assertFalse(conta.estaAtrasada(HOJE.plusDays(4)));
        assertTrue(conta.estaAtrasada(HOJE.plusDays(5)));
        assertEquals(SituacaoConta.ATRASADA, conta.situacaoEm(HOJE.plusDays(5)));

        conta.receber(new BigDecimal("1800.00"), HOJE, "Pix");
        assertFalse(conta.estaAtrasada(HOJE.plusDays(5)));
        assertEquals(SituacaoConta.PAGA, conta.situacaoEm(HOJE.plusDays(5)));
    }
}

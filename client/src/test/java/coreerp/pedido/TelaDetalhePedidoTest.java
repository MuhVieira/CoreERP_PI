package coreerp.pedido;

import coreerp.pagamento.TipoPagamento;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import coreerp.pedido.PersonalizacaoDTO;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TelaDetalhePedidoTest {

    @Test
    void aPersonalizacaoMostraOPrecoDoAdicionalETiraSemCusto() {
        assertEquals("com Morango (+ R$ 6,00 cada), com Granulado, sem Ovos", TelaDetalhePedido.textoDaPersonalizacao(
                List.of(new PersonalizacaoDTO(true, "Morango", new BigDecimal("6.00")),
                        new PersonalizacaoDTO(true, "Granulado", BigDecimal.ZERO),
                        new PersonalizacaoDTO(false, "Ovos", BigDecimal.ZERO))));
    }

    @Test
    void oBotaoDeAvancarSegueOFluxoDoStatus() {
        assertEquals("Enviar para produção", TelaDetalhePedido.textoDoAvanco(StatusPedido.AGUARDANDO_PAGAMENTO, FormaEntrega.ENTREGA));
        assertEquals("Marcar como pronto", TelaDetalhePedido.textoDoAvanco(StatusPedido.EM_PRODUCAO, FormaEntrega.ENTREGA));
        assertEquals("Saiu para entrega", TelaDetalhePedido.textoDoAvanco(StatusPedido.PRONTO, FormaEntrega.ENTREGA));
        assertEquals("Concluir retirada", TelaDetalhePedido.textoDoAvanco(StatusPedido.PRONTO, FormaEntrega.RETIRADA));
        assertEquals("Concluir pedido", TelaDetalhePedido.textoDoAvanco(StatusPedido.EM_ROTA, FormaEntrega.ENTREGA));
        assertNull(TelaDetalhePedido.textoDoAvanco(StatusPedido.CONCLUIDO, FormaEntrega.ENTREGA));
        assertNull(TelaDetalhePedido.textoDoAvanco(StatusPedido.CANCELADO, FormaEntrega.RETIRADA));
    }

    @Test
    void oTipoDoPagamentoCombinaComOValorComoOServidorConfere() {
        BigDecimal saldo = new BigDecimal("600.00");
        assertEquals(TipoPagamento.SINAL, TelaDetalhePedido.tipoDoPagamento(BigDecimal.ZERO, saldo, new BigDecimal("300.00")));
        assertEquals(TipoPagamento.INTEGRAL, TelaDetalhePedido.tipoDoPagamento(BigDecimal.ZERO, saldo, new BigDecimal("600.00")));
        assertEquals(TipoPagamento.QUITACAO, TelaDetalhePedido.tipoDoPagamento(new BigDecimal("300.00"),
                new BigDecimal("300.00"), new BigDecimal("300")));
        assertEquals(TipoPagamento.SINAL, TelaDetalhePedido.tipoDoPagamento(new BigDecimal("300.00"),
                new BigDecimal("300.00"), new BigDecimal("100.00")));
    }

    @Test
    void oValorDigitadoAceitaOJeitoBrasileiro() {
        assertEquals(new BigDecimal("1234.56"), TelaDetalhePedido.lerValor("1.234,56"));
        assertEquals(new BigDecimal("240"), TelaDetalhePedido.lerValor(" 240 "));
        assertEquals(new BigDecimal("240.00"), TelaDetalhePedido.lerValor("R$ 240,00"));
        assertNull(TelaDetalhePedido.lerValor("duzentos"));
        assertNull(TelaDetalhePedido.lerValor("  "));
        assertNull(TelaDetalhePedido.lerValor(null));
    }

    @Test
    void oValorSugeridoApareceComoNoCampo() {
        assertEquals("240,00", TelaDetalhePedido.textoDoValor(new BigDecimal("240")));
        assertEquals("1.234,50", TelaDetalhePedido.textoDoValor(new BigDecimal("1234.5")));
    }
}

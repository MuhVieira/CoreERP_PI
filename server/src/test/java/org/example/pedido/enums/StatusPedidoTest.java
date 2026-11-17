package org.example.pedido.enums;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StatusPedidoTest {

    @Test
    void aguardandoPagamentoSoVaiParaEmProducaoOuCancelado() {
        assertTrue(StatusPedido.AGUARDANDO_PAGAMENTO.podeIrPara(StatusPedido.EM_PRODUCAO));
        assertTrue(StatusPedido.AGUARDANDO_PAGAMENTO.podeIrPara(StatusPedido.CANCELADO));

        assertFalse(StatusPedido.AGUARDANDO_PAGAMENTO.podeIrPara(StatusPedido.PRONTO));
        assertFalse(StatusPedido.AGUARDANDO_PAGAMENTO.podeIrPara(StatusPedido.EM_ROTA));
        assertFalse(StatusPedido.AGUARDANDO_PAGAMENTO.podeIrPara(StatusPedido.CONCLUIDO));
    }

    @Test
    void emProducaoSoVaiParaProntoOuCancelado() {
        assertTrue(StatusPedido.EM_PRODUCAO.podeIrPara(StatusPedido.PRONTO));
        assertTrue(StatusPedido.EM_PRODUCAO.podeIrPara(StatusPedido.CANCELADO));

        assertFalse(StatusPedido.EM_PRODUCAO.podeIrPara(StatusPedido.AGUARDANDO_PAGAMENTO));
        assertFalse(StatusPedido.EM_PRODUCAO.podeIrPara(StatusPedido.EM_ROTA));
        assertFalse(StatusPedido.EM_PRODUCAO.podeIrPara(StatusPedido.CONCLUIDO));
    }

    @Test
    void prontoPodeSairOuCancelarMasNaoVoltar() {
        assertTrue(StatusPedido.PRONTO.podeIrPara(StatusPedido.EM_ROTA));
        assertTrue(StatusPedido.PRONTO.podeIrPara(StatusPedido.CONCLUIDO));
        assertTrue(StatusPedido.PRONTO.podeIrPara(StatusPedido.CANCELADO));

        assertFalse(StatusPedido.PRONTO.podeIrPara(StatusPedido.AGUARDANDO_PAGAMENTO));
        assertFalse(StatusPedido.PRONTO.podeIrPara(StatusPedido.EM_PRODUCAO));
    }

    @Test
    void emRotaSoVaiParaConcluidoOuCancelado() {
        assertTrue(StatusPedido.EM_ROTA.podeIrPara(StatusPedido.CONCLUIDO));
        assertTrue(StatusPedido.EM_ROTA.podeIrPara(StatusPedido.CANCELADO));

        assertFalse(StatusPedido.EM_ROTA.podeIrPara(StatusPedido.AGUARDANDO_PAGAMENTO));
        assertFalse(StatusPedido.EM_ROTA.podeIrPara(StatusPedido.EM_PRODUCAO));
        assertFalse(StatusPedido.EM_ROTA.podeIrPara(StatusPedido.PRONTO));
    }

    @Test
    void concluidoNaoPodeIrParaNenhumOutroStatus() {
        for (StatusPedido destino : StatusPedido.values()) {
            assertFalse(StatusPedido.CONCLUIDO.podeIrPara(destino));
        }
    }

    @Test
    void canceladoNaoPodeIrParaNenhumOutroStatus() {
        for (StatusPedido destino : StatusPedido.values()) {
            assertFalse(StatusPedido.CANCELADO.podeIrPara(destino));
        }
    }

    @Test
    void concluidoECanceladoSaoFinais() {
        assertTrue(StatusPedido.CONCLUIDO.isFinal());
        assertTrue(StatusPedido.CANCELADO.isFinal());
    }

    @Test
    void statusDoMeioDoFluxoNaoSaoFinais() {
        assertFalse(StatusPedido.AGUARDANDO_PAGAMENTO.isFinal());
        assertFalse(StatusPedido.EM_PRODUCAO.isFinal());
        assertFalse(StatusPedido.PRONTO.isFinal());
        assertFalse(StatusPedido.EM_ROTA.isFinal());
    }
}

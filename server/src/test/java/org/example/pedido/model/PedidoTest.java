package org.example.pedido.model;
import org.example.comum.RegraDeNegocioException;
import org.example.pedido.enums.StatusPedido;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

//------------------------------------------

class PedidoTest {

    private Pedido pedidoQuePassouPor(StatusPedido... etapas) {
        Pedido pedido = new Pedido();
        for (StatusPedido etapa : etapas) {
            pedido.avancarPara(etapa);
        }
        return pedido;
    }

//------------------------------------------

    @Test
    void pedidoNovoComecaAguardandoPagamento() {
        Pedido pedido = new Pedido();

        assertEquals(StatusPedido.AGUARDANDO_PAGAMENTO, pedido.getStatusPedido());
    }

    @Test
    void pedidoNovoAvancaProducao(){
        Pedido pedido = new Pedido();

        pedido.avancarPara(StatusPedido.EM_PRODUCAO);

        assertEquals(StatusPedido.EM_PRODUCAO, pedido.getStatusPedido());
    }

    @Test
    void encomendaPercorreOFluxoCompletoAteConcluido() {
        Pedido pedido = pedidoQuePassouPor(
                StatusPedido.EM_PRODUCAO,
                StatusPedido.PRONTO,
                StatusPedido.EM_ROTA,
                StatusPedido.CONCLUIDO);

        assertEquals(StatusPedido.CONCLUIDO, pedido.getStatusPedido());
    }

    @Test
    void retiradaVaiDeProntoDiretoParaConcluido() {
        Pedido pedido = pedidoQuePassouPor(StatusPedido.EM_PRODUCAO, StatusPedido.PRONTO);

        pedido.avancarPara(StatusPedido.CONCLUIDO);

        assertEquals(StatusPedido.CONCLUIDO, pedido.getStatusPedido());
    }

    @Test
    void pedidoNovoNaoPulaParaEmRota() {
        Pedido pedido = new Pedido();

        assertThrows(RegraDeNegocioException.class,
                () -> pedido.avancarPara(StatusPedido.EM_ROTA));
        assertEquals(StatusPedido.AGUARDANDO_PAGAMENTO, pedido.getStatusPedido());
    }

    @Test
    void pedidoProntoNaoVoltaParaEmProducao() {
        Pedido pedido = pedidoQuePassouPor(StatusPedido.EM_PRODUCAO, StatusPedido.PRONTO);

        assertThrows(RegraDeNegocioException.class,
                () -> pedido.avancarPara(StatusPedido.EM_PRODUCAO));
        assertEquals(StatusPedido.PRONTO, pedido.getStatusPedido());
    }

    @Test
    void pedidoConcluidoNaoMudaMaisDeStatus() {
        Pedido pedido = pedidoQuePassouPor(
                StatusPedido.EM_PRODUCAO, StatusPedido.PRONTO, StatusPedido.CONCLUIDO);

        for (StatusPedido destino : StatusPedido.values()) {
            assertThrows(RegraDeNegocioException.class, () -> pedido.avancarPara(destino));
        }
        assertEquals(StatusPedido.CONCLUIDO, pedido.getStatusPedido());
    }

//------------------------------------------

    @Test
    void pedidoNovoPodeSerCancelado() {
        Pedido pedido = new Pedido();

        pedido.cancelar();

        assertEquals(StatusPedido.CANCELADO, pedido.getStatusPedido());
    }

    @Test
    void pedidoEmRotaPodeSerCancelado() {
        Pedido pedido = pedidoQuePassouPor(
                StatusPedido.EM_PRODUCAO, StatusPedido.PRONTO, StatusPedido.EM_ROTA);

        pedido.cancelar();

        assertEquals(StatusPedido.CANCELADO, pedido.getStatusPedido());
    }

    @Test
    void pedidoConcluidoNaoPodeSerCancelado() {
        Pedido pedido = pedidoQuePassouPor(
                StatusPedido.EM_PRODUCAO, StatusPedido.PRONTO, StatusPedido.CONCLUIDO);

        assertThrows(RegraDeNegocioException.class, pedido::cancelar);
        assertEquals(StatusPedido.CONCLUIDO, pedido.getStatusPedido());
    }

    @Test
    void pedidoCanceladoNaoPodeSerCanceladoDeNovo() {
        Pedido pedido = new Pedido();
        pedido.cancelar();

        assertThrows(RegraDeNegocioException.class, pedido::cancelar);
        assertEquals(StatusPedido.CANCELADO, pedido.getStatusPedido());
    }
}

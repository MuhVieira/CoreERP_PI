package coreerp.cozinha;

import coreerp.pedido.FormaEntrega;
import coreerp.pedido.ItemPedidoDTO;
import coreerp.pedido.PedidoDTO;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.TipoPedido;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TelaCozinhaTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 29, 14, 30);

    private static PedidoDTO pedido(int id, StatusPedido status, LocalDateTime registro, String pago, String sinal) {
        return new PedidoDTO(id, 7, "Mariana Souza", null, registro, null, TipoPedido.ENCOMENDA, FormaEntrega.RETIRADA,
                status, null, null, null, List.of(), new BigDecimal("600.00"), new BigDecimal(pago),
                BigDecimal.ZERO, new BigDecimal(sinal));
    }

    private static PedidoDTO pedido(int id, StatusPedido status) {
        return pedido(id, status, AGORA, "0.00", "0.00");
    }

    @Test
    void cadaStatusDaCozinhaTemASuaColuna() {
        assertEquals(TelaCozinha.Etapa.A_PRODUZIR, TelaCozinha.etapa(pedido(1, StatusPedido.AGUARDANDO_PAGAMENTO)));
        assertEquals(TelaCozinha.Etapa.EM_PRODUCAO, TelaCozinha.etapa(pedido(1, StatusPedido.EM_PRODUCAO)));
        assertEquals(TelaCozinha.Etapa.PRONTO, TelaCozinha.etapa(pedido(1, StatusPedido.PRONTO)));
        assertEquals(TelaCozinha.Etapa.EM_ENTREGA, TelaCozinha.etapa(pedido(1, StatusPedido.EM_ROTA)));
    }

    @Test
    void aGrandeEncomendaSemOSinalMinimoNaoChegaACozinha() {
        assertNull(TelaCozinha.etapa(pedido(1, StatusPedido.AGUARDANDO_PAGAMENTO, AGORA, "100.00", "300.00")));
        assertEquals(TelaCozinha.Etapa.A_PRODUZIR,
                TelaCozinha.etapa(pedido(1, StatusPedido.AGUARDANDO_PAGAMENTO, AGORA, "300.00", "300.00")));
    }

    @Test
    void pedidoConcluidoOuCanceladoSaiDoQuadro() {
        assertNull(TelaCozinha.etapa(pedido(1, StatusPedido.CONCLUIDO)));
        assertNull(TelaCozinha.etapa(pedido(1, StatusPedido.CANCELADO)));
    }

    @Test
    void oQuadroMostraSoOsPedidosDaCozinhaDoMaisAntigoParaOMaisNovo() {
        List<PedidoDTO> quadro = TelaCozinha.doQuadro(List.of(
                pedido(3, StatusPedido.EM_PRODUCAO, AGORA.minusMinutes(5), "0.00", "0.00"),
                pedido(4, StatusPedido.CONCLUIDO, AGORA.minusHours(3), "0.00", "0.00"),
                pedido(1, StatusPedido.PRONTO, AGORA.minusHours(1), "0.00", "0.00"),
                pedido(2, StatusPedido.AGUARDANDO_PAGAMENTO, AGORA.minusHours(1), "0.00", "0.00")));

        assertEquals(List.of(1, 2, 3), quadro.stream().map(PedidoDTO::id).toList());
    }

    @Test
    void aComandaDizHaQuantoTempoOPedidoFoiRegistrado() {
        assertEquals("agora há pouco", TelaCozinha.haQuantoTempo(AGORA.minusSeconds(30), AGORA));
        assertEquals("há 25 min", TelaCozinha.haQuantoTempo(AGORA.minusMinutes(25), AGORA));
        assertEquals("há 2h05", TelaCozinha.haQuantoTempo(AGORA.minusMinutes(125), AGORA));
        assertEquals("desde 27/11", TelaCozinha.haQuantoTempo(AGORA.minusDays(2), AGORA));
    }

    @Test
    void cadaItemApareceComAQuantidade() {
        assertEquals("6×  Bolo de pote", TelaCozinha.linhaDoItem(
                new ItemPedidoDTO(1, "Bolo de pote", 6, BigDecimal.TEN, BigDecimal.TEN, "sem lactose")));
    }

    @Test
    void oTopoDizQuantasComandasHaEQuandoOQuadroFoiAtualizado() {
        assertEquals("1 comanda no quadro  ·  atualizado às 14:30:00", TelaCozinha.resumo(1, AGORA));
        assertEquals("3 comandas no quadro  ·  atualizado às 14:30:00", TelaCozinha.resumo(3, AGORA));
    }

    @Test
    void oQuadroVaiPelaDataCombinadaDaEntregaQuandoElaExiste() {
        PedidoDTO semData = pedido(1, StatusPedido.EM_PRODUCAO, AGORA.minusHours(3), "0.00", "0.00");
        PedidoDTO amanha = comEntrega(pedido(2, StatusPedido.EM_PRODUCAO, AGORA.minusHours(5), "0.00", "0.00"),
                AGORA.plusDays(1));
        PedidoDTO daquiAPouco = comEntrega(pedido(3, StatusPedido.EM_PRODUCAO, AGORA.minusHours(1), "0.00", "0.00"),
                AGORA.plusHours(2));

        assertEquals(List.of(1, 3, 2), TelaCozinha.doQuadro(List.of(amanha, daquiAPouco, semData)).stream()
                .map(PedidoDTO::id).toList());
        assertEquals(AGORA.minusHours(3), TelaCozinha.horaDeSair(semData));
    }

    private static PedidoDTO comEntrega(PedidoDTO p, LocalDateTime quando) {
        return new PedidoDTO(p.id(), p.idCliente(), p.cliente(), p.telefone(), p.dataHora(), quando, p.tipo(),
                p.formaEntrega(), p.status(), p.endereco(), p.bairro(), p.observacoes(), p.itens(), p.total(),
                p.totalPago(), p.saldoDevedor(), p.sinalMinimo());
    }
}

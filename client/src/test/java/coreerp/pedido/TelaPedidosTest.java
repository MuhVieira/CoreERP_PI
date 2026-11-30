package coreerp.pedido;

import coreerp.comum.RegraDeNegocioException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.rmi.RemoteException;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TelaPedidosTest {

    private static PedidoDTO pedido(StatusPedido status, FormaEntrega forma, String bairro,
                                    String pago, String sinal, List<ItemPedidoDTO> itens) {
        return new PedidoDTO(1, 7, "Mariana Souza", null, LocalDateTime.of(2026, 11, 28, 9, 30),
                null, TipoPedido.ENCOMENDA, forma, status, bairro == null ? null : "Rua das Acácias, 214", bairro, null,
                itens, new BigDecimal("600.00"), new BigDecimal(pago), BigDecimal.ZERO, new BigDecimal(sinal));
    }

    private static ItemPedidoDTO item(int quantidade, String produto) {
        return new ItemPedidoDTO(1, produto, quantidade, BigDecimal.TEN, BigDecimal.TEN, null);
    }

    @Test
    void aGrandeEncomendaSemOSinalMinimoFicaBloqueada() {
        assertTrue(TelaPedidos.faltaSinal(pedido(StatusPedido.AGUARDANDO_PAGAMENTO, FormaEntrega.RETIRADA, null,
                "100.00", "300.00", List.of())));
        assertFalse(TelaPedidos.faltaSinal(pedido(StatusPedido.AGUARDANDO_PAGAMENTO, FormaEntrega.RETIRADA, null,
                "300.00", "300.00", List.of())));
    }

    @Test
    void oPedidoSemSinalMinimoOuForaDaEsperaNaoFicaBloqueado() {
        assertFalse(TelaPedidos.faltaSinal(pedido(StatusPedido.AGUARDANDO_PAGAMENTO, FormaEntrega.RETIRADA, null,
                "0.00", "0.00", List.of())));
        assertFalse(TelaPedidos.faltaSinal(pedido(StatusPedido.CANCELADO, FormaEntrega.RETIRADA, null,
                "0.00", "0.00", List.of())));
        assertFalse(TelaPedidos.faltaSinal(pedido(StatusPedido.EM_PRODUCAO, FormaEntrega.RETIRADA, null,
                "100.00", "300.00", List.of())));
    }

    @Test
    void oResumoMostraOPrimeiroItemEQuantosHaAlemDele() {
        assertEquals("Sem itens", TelaPedidos.resumoDosItens(List.of()));
        assertEquals("Torta de limão", TelaPedidos.resumoDosItens(List.of(item(1, "Torta de limão"))));
        assertEquals("6× Bolo de pote", TelaPedidos.resumoDosItens(List.of(item(6, "Bolo de pote"))));
        assertEquals("Bolo de festa + 1 item",
                TelaPedidos.resumoDosItens(List.of(item(1, "Bolo de festa"), item(2, "Brigadeiro"))));
        assertEquals("2× Bolo de festa + 2 itens", TelaPedidos.resumoDosItens(
                List.of(item(2, "Bolo de festa"), item(1, "Brigadeiro"), item(1, "Beijinho"))));
    }

    @Test
    void aEntregaMostraOBairroEARetiradaOBalcao() {
        assertEquals("Retirada no balcão", TelaPedidos.comoEntrega(pedido(StatusPedido.PRONTO, FormaEntrega.RETIRADA,
                null, "0.00", "0.00", List.of())));
        assertEquals("Entrega · Centro", TelaPedidos.comoEntrega(pedido(StatusPedido.PRONTO, FormaEntrega.ENTREGA,
                "Centro", "0.00", "0.00", List.of())));
        assertEquals("Entrega", TelaPedidos.comoEntrega(pedido(StatusPedido.PRONTO, FormaEntrega.ENTREGA,
                null, "0.00", "0.00", List.of())));
    }

    @Test
    void aEncomendaMostraODiaEAHoraCombinados() {
        PedidoDTO p = pedido(StatusPedido.PRONTO, FormaEntrega.ENTREGA, "Centro", "0.00", "0.00", List.of());
        PedidoDTO combinado = new PedidoDTO(p.id(), p.idCliente(), p.cliente(), p.telefone(), p.dataHora(),
                LocalDateTime.of(2026, 12, 2, 14, 0), p.tipo(), p.formaEntrega(), p.status(), p.endereco(), p.bairro(),
                p.observacoes(), p.itens(), p.total(), p.totalPago(), p.saldoDevedor(), p.sinalMinimo());

        assertEquals("Entrega · Centro · 02/12 14:00", TelaPedidos.comoEntrega(combinado));
    }

    @Test
    void oTelefoneApareceComDddEHifen() {
        assertEquals("(11) 98421-3307", TelaPedidos.telefone("11984213307"));
        assertEquals("(11) 3214-5566", TelaPedidos.telefone("1132145566"));
        assertEquals("984213307", TelaPedidos.telefone("984213307"));
    }

    @Test
    void aRegraDoServidorApareceComoVeioEOErroDeRedeExplicaOQueConferir() {
        assertEquals("Falta o sinal.", TelaPedidos.mensagemDeFalha(new RegraDeNegocioException("Falta o sinal.")));
        assertTrue(TelaPedidos.mensagemDeFalha(new RemoteException("recusada")).startsWith("Não foi possível falar com o servidor"));
    }

    @Test
    void oAlertaDeFaltaListaCadaInsumoComQuantoPrecisaEQuantoTem() {
        String alerta = TelaPedidos.alertaDeFaltas(List.of(
                new FaltaInsumoDTO(1, "Leite condensado", "g", new BigDecimal("790"), new BigDecimal("395")),
                new FaltaInsumoDTO(2, "Ovo", "un", new BigDecimal("6"), new BigDecimal("2"))));

        assertTrue(alerta.startsWith("Falta estoque para produzir este pedido (RN10):"));
        assertTrue(alerta.contains("• Leite condensado: precisa de 790 g, tem 395"));
        assertTrue(alerta.contains("• Ovo: precisa de 6 un, tem 2"));
    }

    @Test
    void cadaStatusDoServidorTemOSeuSelo() {
        for (StatusPedido status : StatusPedido.values()) {
            assertEquals(status.name(), StatusExibicao.de(status).name());
        }
    }
}

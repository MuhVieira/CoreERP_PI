package coreerp.entrega.remoto;

import coreerp.comum.Rede;
import coreerp.comum.RegraDeNegocioException;
import coreerp.entrega.EntregaDTO;
import coreerp.entrega.EntregaRemoto;
import coreerp.entrega.SaidaParaEntregaDTO;
import coreerp.entrega.dao.EntregaEmMemoriaDAO;
import coreerp.entrega.service.EntregaService;
import coreerp.pedido.FormaEntrega;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.model.Pedido;
import coreerp.servidor.ServidorRmi;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.ServerSocket;
import java.rmi.registry.LocateRegistry;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A saída para entrega pela rede, com RMI de verdade numa porta livre: confere a entrega gravada,
 * o pedido em rota e a mensagem das recusas.
 */
class EntregaPelaRedeTest {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 30, 15, 0);

    private final Map<Integer, Pedido> pedidos = new HashMap<>();
    private ServidorRmi servidor;
    private EntregaRemoto remoto;

    @BeforeEach
    void subirServidor() throws Exception {
        Pedido pronto = new Pedido();
        pronto.setIdPedido(8);
        pronto.setFormaEntrega(FormaEntrega.ENTREGA);
        pronto.avancarPara(StatusPedido.EM_PRODUCAO);
        pronto.avancarPara(StatusPedido.PRONTO);
        pedidos.put(8, pronto);
        EntregaService service = new EntregaService(new EntregaEmMemoriaDAO(), pedidos::get,
                Clock.fixed(AGORA.atZone(FUSO).toInstant(), FUSO));
        int porta = portaLivre();
        servidor = ServidorRmi.iniciar(porta);
        servidor.publicar(EntregaRemoto.class, new EntregaRemotoImpl(service,
                (id, quem) -> {
                    assertEquals(7, quem);
                    pedidos.get(id).avancarPara(StatusPedido.EM_ROTA);
                }));
        remoto = (EntregaRemoto) LocateRegistry.getRegistry("localhost", porta)
                .lookup(Rede.nomeNoRegistro(EntregaRemoto.class));
    }

    @AfterEach
    void derrubarServidor() {
        servidor.close();
    }

    @Test
    void saidaPelaRedeGravaEPoeOPedidoEmRota() throws Exception {
        assertNull(remoto.buscarDoPedido(8));

        EntregaDTO entrega = remoto.registrarSaida(7, new SaidaParaEntregaDTO(8, "Diego Martins Pereira",
                new BigDecimal("9.00"), new BigDecimal("14.00")));

        assertTrue(entrega.id() > 0);
        assertTrue(entrega.saiu());
        assertEquals(AGORA, entrega.dataHoraSaida());
        assertEquals(new BigDecimal("5.00"), entrega.resultado());
        assertEquals(StatusPedido.EM_ROTA, pedidos.get(8).getStatusPedido());
        assertEquals(entrega, remoto.buscarDoPedido(8));
        assertEquals(List.of(entrega), remoto.listarDoPeriodo(LocalDate.of(2026, 11, 30), LocalDate.of(2026, 11, 30)));
    }

    @Test
    void recusaChegaComAMensagem() {
        RegraDeNegocioException semEntregador = assertThrows(RegraDeNegocioException.class,
                () -> remoto.registrarSaida(7, new SaidaParaEntregaDTO(8, "", null, null)));
        assertEquals("Informe quem vai levar o pedido.", semEntregador.getMessage());
        assertThrows(RegraDeNegocioException.class, () -> remoto.registrarSaida(7, null));
        assertEquals(StatusPedido.PRONTO, pedidos.get(8).getStatusPedido());
    }

    private static int portaLivre() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}

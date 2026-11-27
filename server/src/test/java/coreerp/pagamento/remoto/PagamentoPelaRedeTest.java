package coreerp.pagamento.remoto;

import coreerp.cliente.model.Cliente;
import coreerp.comum.Rede;
import coreerp.comum.RegraDeNegocioException;
import coreerp.pagamento.FormaPagamento;
import coreerp.pagamento.NovoPagamentoDTO;
import coreerp.pagamento.PagamentoDTO;
import coreerp.pagamento.PagamentoRemoto;
import coreerp.pagamento.TipoPagamento;
import coreerp.pagamento.dao.PagamentoEmMemoriaDAO;
import coreerp.pagamento.service.PagamentoService;
import coreerp.pagamento.service.TaxasDePagamento;
import coreerp.pedido.FormaEntrega;
import coreerp.pedido.TipoPedido;
import coreerp.pedido.dao.PedidoEmMemoriaDAO;
import coreerp.pedido.model.ItemPedido;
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
import java.time.ZonedDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Os pagamentos chamados pela rede, com RMI de verdade numa porta livre: confere que a taxa é
 * calculada no servidor, que os DTOs chegam inteiros na estação e que a
 * {@link RegraDeNegocioException} chega com a mensagem.
 */
class PagamentoPelaRedeTest {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 27, 16, 0);

    private ServidorRmi servidor;
    private PagamentoRemoto remoto;
    private int idPedido;

    @BeforeEach
    void subirServidor() throws Exception {
        PedidoEmMemoriaDAO pedidos = new PedidoEmMemoriaDAO();
        Pedido pedido = new Pedido();
        pedido.setCliente(new Cliente("Mariana Souza", "32165498791", LocalDate.of(1990, 4, 12)));
        pedido.setTipoPedido(TipoPedido.ENCOMENDA);
        pedido.setFormaEntrega(FormaEntrega.RETIRADA);
        pedido.adicionarItem(new ItemPedido(1, 1, new BigDecimal("200.00")));
        pedidos.salvar(pedido);
        idPedido = pedido.getIdPedido();

        Clock relogio = Clock.fixed(ZonedDateTime.of(AGORA, FUSO).toInstant(), FUSO);
        PagamentoService service = new PagamentoService(new PagamentoEmMemoriaDAO(), pedidos,
                TaxasDePagamento.padrao(), relogio);

        int porta = portaLivre();
        servidor = ServidorRmi.iniciar(porta);
        servidor.publicar(PagamentoRemoto.class, new PagamentoRemotoImpl(service));
        remoto = (PagamentoRemoto) LocateRegistry.getRegistry("localhost", porta)
                .lookup(Rede.nomeNoRegistro(PagamentoRemoto.class));
    }

    @AfterEach
    void derrubarServidor() {
        servidor.close();
    }

    @Test
    void registraOSinalComATaxaCalculadaNoServidorEAHoraDoServidor() throws Exception {
        PagamentoDTO sinal = remoto.registrar(new NovoPagamentoDTO(idPedido, new BigDecimal("100.00"),
                FormaPagamento.CARTAO_CREDITO, TipoPagamento.SINAL, null));

        assertTrue(sinal.id() > 0);
        assertEquals(idPedido, sinal.idPedido());
        assertEquals(new BigDecimal("100.00"), sinal.valorPago());
        assertEquals(FormaPagamento.CARTAO_CREDITO, sinal.forma());
        assertEquals(TipoPagamento.SINAL, sinal.tipo());
        assertEquals(new BigDecimal("3.50"), sinal.taxaAplicada());
        assertEquals(new BigDecimal("96.50"), sinal.valorLiquido());
        assertEquals(AGORA, sinal.dataHora());
    }

    @Test
    void oHistoricoVoltaNaOrdemEmQueFoiPago() throws Exception {
        LocalDateTime ontem = AGORA.minusDays(1);
        remoto.registrar(new NovoPagamentoDTO(idPedido, new BigDecimal("100.00"), FormaPagamento.PIX,
                TipoPagamento.SINAL, ontem));
        remoto.registrar(new NovoPagamentoDTO(idPedido, new BigDecimal("100.00"), FormaPagamento.DINHEIRO,
                TipoPagamento.QUITACAO, null));

        List<PagamentoDTO> historico = remoto.listarDoPedido(idPedido);

        assertEquals(List.of(TipoPagamento.SINAL, TipoPagamento.QUITACAO),
                historico.stream().map(PagamentoDTO::tipo).toList());
        assertEquals(ontem, historico.get(0).dataHora());
    }

    @Test
    void pedidoSemPagamentoTemHistoricoVazio() throws Exception {
        assertEquals(List.of(), remoto.listarDoPedido(idPedido));
    }

    @Test
    void valorAcimaDoSaldoChegaComoRegraDeNegocio() {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> remoto.registrar(
                new NovoPagamentoDTO(idPedido, new BigDecimal("250.00"), FormaPagamento.PIX, TipoPagamento.INTEGRAL, null)));

        assertEquals("O valor de R$ 250,00 é maior que o saldo devedor do pedido #" + idPedido + ", de R$ 200,00.",
                erro.getMessage());
    }

    @Test
    void dataFuturaChegaComoRegraDeNegocio() {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> remoto.registrar(
                new NovoPagamentoDTO(idPedido, new BigDecimal("100.00"), FormaPagamento.PIX, TipoPagamento.SINAL,
                        AGORA.plusMinutes(5))));

        assertEquals("A data e a hora do pagamento não podem ser depois de agora.", erro.getMessage());
    }

    @Test
    void pagamentoVazioChegaComoRegraDeNegocio() {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> remoto.registrar(null));

        assertEquals("Informe o pagamento.", erro.getMessage());
    }

    private static int portaLivre() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}

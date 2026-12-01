package coreerp.pagamento.service;

import coreerp.cliente.model.Cliente;
import coreerp.cliente.model.Endereco;
import coreerp.comum.RegraDeNegocioException;
import coreerp.pagamento.FormaPagamento;
import coreerp.pagamento.TipoPagamento;
import coreerp.pagamento.dao.PagamentoEmMemoriaDAO;
import coreerp.pagamento.model.Pagamento;
import coreerp.pedido.dao.PedidoEmMemoriaDAO;
import coreerp.pedido.FormaEntrega;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.TipoPedido;
import coreerp.pedido.model.ItemPedido;
import coreerp.pedido.model.Pedido;
import coreerp.pedido.service.ParametrosDoPedido;
import coreerp.pedido.service.PedidoService;
import coreerp.pedido.service.ProducaoDoPedido;
import coreerp.producao.model.FaltaInsumo;
import coreerp.usuario.service.CenarioDeUsuarios;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes do {@link PagamentoService} com os DAOs em memória, junto com o {@link PedidoService}
 * de verdade, para conferir o sinal (RN02) e o saldo (RN04) com os pagamentos registrados.
 */
class PagamentoServiceTest {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 27, 14, 30);
    private static final int ID_BOLO = 1;

    private PagamentoEmMemoriaDAO dao;
    private PagamentoService service;
    private PedidoService pedidos;
    private PedidoEmMemoriaDAO pedidoDAO;
    private Clock relogio;
    private final CenarioDeUsuarios usuarios = new CenarioDeUsuarios();

    private static final ProducaoDoPedido PRODUCAO_SEM_FALTAS = new ProducaoDoPedido() {
        @Override
        public List<FaltaInsumo> verificarFaltas(Pedido pedido) {
            return List.of();
        }

        @Override
        public void baixarEstoque(Pedido pedido) {
        }

        @Override
        public BigDecimal registrarPerda(int idPedido) {
            return BigDecimal.ZERO;
        }
    };

    @BeforeEach
    void prepararDados() {
        Map<FormaPagamento, BigDecimal> percentuais = new EnumMap<>(TaxasDePagamento.padrao().percentuais());
        percentuais.put(FormaPagamento.CARTAO_DEBITO, new BigDecimal("2"));
        relogio = Clock.fixed(ZonedDateTime.of(AGORA, FUSO).toInstant(), FUSO);
        pedidoDAO = new PedidoEmMemoriaDAO();
        dao = new PagamentoEmMemoriaDAO();
        service = new PagamentoService(dao, pedidoDAO, new TaxasDePagamento(percentuais), relogio);
        pedidos = new PedidoService(pedidoDAO, service, PRODUCAO_SEM_FALTAS,
                new ParametrosDoPedido(new BigDecimal("50"), new BigDecimal("500.00")), usuarios.dao, relogio);
    }

    private int pedidoDe(TipoPedido tipo, String total) {
        Cliente ana = new Cliente("Ana Paula Ribeiro", "32165498791", LocalDate.of(1990, 4, 12));
        ana.adicionarEndereco(new Endereco("13330010", "Rua Pedro Gonçalves", "120", null,
                "Centro", "Indaiatuba", "SP"));
        Pedido pedido = new Pedido();
        pedido.setCliente(ana);
        pedido.setTipoPedido(tipo);
        pedido.setFormaEntrega(FormaEntrega.RETIRADA);
        pedido.setDataHoraEntrega(LocalDateTime.of(2030, 1, 10, 14, 0));
        pedido.adicionarItem(new ItemPedido(ID_BOLO, 1, new BigDecimal(total)));
        return pedidos.registrar(pedido).getIdPedido();
    }

    private Pagamento pagar(int idPedido, String valor, FormaPagamento forma, TipoPagamento tipo) {
        return service.registrar(idPedido, new BigDecimal(valor), forma, tipo, null);
    }

    @Test
    void registraOSinalComADataEAHoraAtuais() {
        int id = pedidoDe(TipoPedido.ENCOMENDA, "200.00");

        Pagamento sinal = pagar(id, "100.00", FormaPagamento.PIX, TipoPagamento.SINAL);

        assertTrue(sinal.getIdPagamento() > 0);
        assertEquals(AGORA, sinal.getDataHoraPagamento());
        assertEquals(new BigDecimal("0.00"), sinal.getTaxaAplicada());
        assertEquals(new BigDecimal("100.00"), service.totalPago(id));
        assertEquals(new BigDecimal("100.00"), pedidos.calcularSaldoDevedor(id));
    }

    @Test
    void pagamentoDoSaldoComTaxaZeraOSaldoEDeixaConcluir() {
        int id = pedidoDe(TipoPedido.ENCOMENDA, "200.00");
        pagar(id, "50.00", FormaPagamento.DINHEIRO, TipoPagamento.SINAL);
        pedidos.liberarParaProducao(id, usuarios.lucas.getIdFuncionario(), false);
        pedidos.marcarComoPronto(id, usuarios.lucas.getIdFuncionario());

        Pagamento quitacao = pagar(id, "150.00", FormaPagamento.CARTAO_DEBITO, TipoPagamento.QUITACAO);
        pedidos.concluir(id, usuarios.lucas.getIdFuncionario());

        assertEquals(new BigDecimal("3.00"), quitacao.getTaxaAplicada());
        assertEquals(new BigDecimal("147.00"), quitacao.getValorLiquido());
        assertEquals(new BigDecimal("0.00"), pedidos.calcularSaldoDevedor(id));
        assertEquals(StatusPedido.CONCLUIDO, pedidos.buscar(id).getStatusPedido());
    }

    @Test
    void grandeEncomendaSoVaiParaACozinhaDepoisDoSinal() {
        int id = pedidoDe(TipoPedido.ENCOMENDA, "600.00");

        assertThrows(RegraDeNegocioException.class, () -> pedidos.liberarParaProducao(id, usuarios.lucas.getIdFuncionario(), false));
        pagar(id, "300.00", FormaPagamento.PIX, TipoPagamento.SINAL);
        pedidos.liberarParaProducao(id, usuarios.lucas.getIdFuncionario(), false);

        assertEquals(StatusPedido.EM_PRODUCAO, pedidos.buscar(id).getStatusPedido());
    }

    @Test
    void pagamentoIntegralQuitaOPedidoDeUmaVez() {
        int id = pedidoDe(TipoPedido.BALCAO, "89.90");

        pagar(id, "89.90", FormaPagamento.CARTAO_CREDITO, TipoPagamento.INTEGRAL);

        assertEquals(new BigDecimal("0.00"), pedidos.calcularSaldoDevedor(id));
    }

    @Test
    void aceitaADataEAHoraInformadasNoPassado() {
        int id = pedidoDe(TipoPedido.BALCAO, "89.90");
        pedidos.buscar(id).setDataHoraPedido(AGORA.minusDays(2));
        LocalDateTime ontem = AGORA.minusDays(1);

        Pagamento pagamento = service.registrar(id, new BigDecimal("89.90"), FormaPagamento.PIX,
                TipoPagamento.INTEGRAL, ontem);

        assertEquals(ontem, pagamento.getDataHoraPagamento());
    }

    @Test
    void recusaDataEHoraAntesDoRegistroDoPedido() {
        int id = pedidoDe(TipoPedido.BALCAO, "89.90");

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> service.registrar(id,
                new BigDecimal("89.90"), FormaPagamento.PIX, TipoPagamento.INTEGRAL, AGORA.minusMinutes(1)));

        assertTrue(erro.getMessage().contains("27/11/2026 14:30"));
        assertTrue(dao.listarPorPedido(id).isEmpty());
        assertEquals(AGORA, service.registrar(id, new BigDecimal("89.90"), FormaPagamento.PIX,
                TipoPagamento.INTEGRAL, AGORA).getDataHoraPagamento());
    }

    @Test
    void taxaDeEntregaEntraNoSaldoEQuitaComOPagamentoDela() {
        Map<Integer, BigDecimal> taxas = new HashMap<>();
        PagamentoService comEntregas = new PagamentoService(dao, pedidoDAO, () -> TaxasDePagamento.padrao(),
                id -> taxas.getOrDefault(id, BigDecimal.ZERO), relogio);
        int id = pedidoDe(TipoPedido.BALCAO, "89.90");
        comEntregas.registrar(id, new BigDecimal("89.90"), FormaPagamento.PIX, TipoPagamento.INTEGRAL, null);
        taxas.put(id, new BigDecimal("10.00"));

        assertThrows(RegraDeNegocioException.class, () -> comEntregas.registrar(id, new BigDecimal("10.01"),
                FormaPagamento.PIX, TipoPagamento.QUITACAO, null));
        comEntregas.registrar(id, new BigDecimal("10.00"), FormaPagamento.DINHEIRO, TipoPagamento.QUITACAO, null);

        assertEquals(new BigDecimal("99.90"), comEntregas.totalPago(id));
        assertThrows(RegraDeNegocioException.class, () -> comEntregas.registrar(id, new BigDecimal("1.00"),
                FormaPagamento.PIX, TipoPagamento.QUITACAO, null));
    }

    @Test
    void recusaDataEHoraFuturas() {
        int id = pedidoDe(TipoPedido.BALCAO, "89.90");

        assertThrows(RegraDeNegocioException.class, () -> service.registrar(id, new BigDecimal("89.90"),
                FormaPagamento.PIX, TipoPagamento.INTEGRAL, AGORA.plusMinutes(1)));
        assertTrue(dao.listarPorPedido(id).isEmpty());
    }

    @Test
    void recusaPedidoQueNaoExiste() {
        assertThrows(RegraDeNegocioException.class,
                () -> pagar(99, "10.00", FormaPagamento.PIX, TipoPagamento.SINAL));
    }

    @Test
    void recusaPedidoCancelado() {
        int id = pedidoDe(TipoPedido.BALCAO, "89.90");
        pedidos.cancelar(id, usuarios.lucas.getIdFuncionario());

        assertThrows(RegraDeNegocioException.class,
                () -> pagar(id, "89.90", FormaPagamento.PIX, TipoPagamento.INTEGRAL));
    }

    @Test
    void recusaPedidoConcluido() {
        int id = pedidoDe(TipoPedido.BALCAO, "89.90");
        pedidos.liberarParaProducao(id, usuarios.lucas.getIdFuncionario(), false);
        pedidos.marcarComoPronto(id, usuarios.lucas.getIdFuncionario());
        pedidos.concluirComExcecao(id, usuarios.lucas.getIdFuncionario(), "Cliente pagou na entrega");

        assertThrows(RegraDeNegocioException.class,
                () -> pagar(id, "89.90", FormaPagamento.PIX, TipoPagamento.INTEGRAL));
    }

    @Test
    void recusaValorMaiorQueOSaldo() {
        int id = pedidoDe(TipoPedido.ENCOMENDA, "200.00");
        pagar(id, "50.00", FormaPagamento.PIX, TipoPagamento.SINAL);

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> pagar(id, "150.01", FormaPagamento.PIX, TipoPagamento.QUITACAO));
        assertTrue(erro.getMessage().contains("R$ 150,00"), erro.getMessage());
        assertEquals(new BigDecimal("50.00"), service.totalPago(id));
    }

    @Test
    void recusaPagamentoDePedidoQuitado() {
        int id = pedidoDe(TipoPedido.BALCAO, "89.90");
        pagar(id, "89.90", FormaPagamento.PIX, TipoPagamento.INTEGRAL);

        assertThrows(RegraDeNegocioException.class,
                () -> pagar(id, "1.00", FormaPagamento.PIX, TipoPagamento.SINAL));
    }

    @Test
    void sinalNaoPodeQuitarOPedido() {
        int id = pedidoDe(TipoPedido.BALCAO, "89.90");

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> pagar(id, "89.90", FormaPagamento.PIX, TipoPagamento.SINAL));
        assertTrue(erro.getMessage().contains("Integral"), erro.getMessage());
    }

    @Test
    void integralPrecisaSerOTotalEOPrimeiroPagamento() {
        int id = pedidoDe(TipoPedido.ENCOMENDA, "200.00");

        assertThrows(RegraDeNegocioException.class,
                () -> pagar(id, "100.00", FormaPagamento.PIX, TipoPagamento.INTEGRAL));
        pagar(id, "100.00", FormaPagamento.PIX, TipoPagamento.SINAL);
        assertThrows(RegraDeNegocioException.class,
                () -> pagar(id, "100.00", FormaPagamento.PIX, TipoPagamento.INTEGRAL));
    }

    @Test
    void quitacaoPrecisaDeUmPagamentoAnteriorEZerarOSaldo() {
        int id = pedidoDe(TipoPedido.ENCOMENDA, "200.00");

        assertThrows(RegraDeNegocioException.class,
                () -> pagar(id, "200.00", FormaPagamento.PIX, TipoPagamento.QUITACAO));
        pagar(id, "100.00", FormaPagamento.PIX, TipoPagamento.SINAL);
        assertThrows(RegraDeNegocioException.class,
                () -> pagar(id, "60.00", FormaPagamento.PIX, TipoPagamento.QUITACAO));
        assertEquals(new BigDecimal("100.00"), service.totalPago(id));
    }

    @Test
    void totalPagoSomaOsValoresSemDescontarAsTaxas() {
        int id = pedidoDe(TipoPedido.ENCOMENDA, "306.00");
        pagar(id, "153.00", FormaPagamento.PIX, TipoPagamento.SINAL);
        pagar(id, "153.00", FormaPagamento.CARTAO_CREDITO, TipoPagamento.QUITACAO);

        assertEquals(new BigDecimal("306.00"), service.totalPago(id));
        assertEquals(new BigDecimal("0.00"), service.totalPago(99));
    }

    @Test
    void listaSoOsPagamentosDoPedidoEmOrdem() {
        int bolo = pedidoDe(TipoPedido.ENCOMENDA, "200.00");
        int doces = pedidoDe(TipoPedido.BALCAO, "40.00");
        pedidos.buscar(bolo).setDataHoraPedido(AGORA.minusDays(3));
        service.registrar(bolo, new BigDecimal("50.00"), FormaPagamento.PIX, TipoPagamento.SINAL, null);
        service.registrar(bolo, new BigDecimal("30.00"), FormaPagamento.DINHEIRO, TipoPagamento.SINAL, AGORA.minusDays(2));

        assertThrows(RegraDeNegocioException.class, () -> pagar(doces, "41.00", FormaPagamento.PIX, TipoPagamento.INTEGRAL));
        List<Pagamento> doBolo = service.listarDoPedido(bolo);

        assertEquals(List.of(new BigDecimal("30.00"), new BigDecimal("50.00")),
                doBolo.stream().map(Pagamento::getValorPago).toList());
        assertTrue(service.listarDoPedido(doces).isEmpty());
    }
}

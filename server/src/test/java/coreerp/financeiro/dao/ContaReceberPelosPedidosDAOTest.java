package coreerp.financeiro.dao;

import coreerp.cliente.model.Cliente;
import coreerp.comum.RegraDeNegocioException;
import coreerp.financeiro.SituacaoConta;
import coreerp.financeiro.model.ContaReceber;
import coreerp.financeiro.service.ContaReceberService;
import coreerp.pagamento.FormaPagamento;
import coreerp.pagamento.TipoPagamento;
import coreerp.pagamento.dao.PagamentoEmMemoriaDAO;
import coreerp.pagamento.model.Pagamento;
import coreerp.pagamento.service.PagamentoService;
import coreerp.pagamento.service.TaxasDePagamento;
import coreerp.pedido.FormaEntrega;
import coreerp.pedido.TipoPedido;
import coreerp.pedido.dao.PedidoEmMemoriaDAO;
import coreerp.pedido.model.ItemPedido;
import coreerp.pedido.model.Pedido;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * As contas a receber montadas pelos pedidos e pagamentos (RF04), com o {@link PagamentoService} de
 * verdade sobre os DAOs em memória: o valor recebido pelo Financeiro vira pagamento do pedido.
 */
class ContaReceberPelosPedidosDAOTest {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 30, 10, 0);

    private PedidoEmMemoriaDAO pedidos;
    private PagamentoEmMemoriaDAO pagamentosDAO;
    private PagamentoService pagamentos;
    private ContaReceberPelosPedidosDAO dao;
    private ContaReceberService service;

    @BeforeEach
    void prepararDados() {
        Clock relogio = Clock.fixed(ZonedDateTime.of(AGORA, FUSO).toInstant(), FUSO);
        pedidos = new PedidoEmMemoriaDAO();
        pagamentosDAO = new PagamentoEmMemoriaDAO();
        pagamentos = new PagamentoService(pagamentosDAO, pedidos, TaxasDePagamento.padrao(), relogio);
        dao = new ContaReceberPelosPedidosDAO(pedidos::listarPedidos, pagamentosDAO::listarTodos,
                (idPedido, valor, forma, tipo) -> pagamentos.registrar(idPedido, valor, forma, tipo, null));
        service = new ContaReceberService(dao, relogio);
    }

    private Pedido pedido(String nome, String total, LocalDateTime entrega, String observacoes) {
        Pedido pedido = new Pedido();
        pedido.setCliente(new Cliente(nome, "32165498791", null));
        pedido.setTipoPedido(TipoPedido.ENCOMENDA);
        pedido.setFormaEntrega(FormaEntrega.RETIRADA);
        pedido.setDataHoraPedido(AGORA.minusDays(3));
        pedido.setDataHoraEntrega(entrega);
        pedido.setObservacoes(observacoes);
        pedido.adicionarItem(new ItemPedido(1, 1, new BigDecimal(total)));
        pedidos.salvar(pedido);
        return pedido;
    }

    @Test
    void cadaPedidoEhUmaContaComOsPagamentosEVenceNaDataDaEntrega() {
        Pedido bolo = pedido("Ana Paula Ribeiro", "180.00", AGORA.plusDays(2), "Festa da Ana");
        Pedido torta = pedido("Carlos Menezes", "95.00", null, null);
        pagamentos.registrar(bolo.getIdPedido(), new BigDecimal("90.00"), FormaPagamento.PIX, TipoPagamento.SINAL,
                AGORA.minusDays(1));

        List<ContaReceber> contas = dao.listarTodas();

        assertEquals(List.of(torta.getIdPedido(), bolo.getIdPedido()), contas.stream().map(c -> c.getIdPedido()).toList());
        ContaReceber daAna = dao.buscarPorId(bolo.getIdPedido());
        assertEquals(bolo.getIdPedido(), daAna.getId());
        assertEquals("Ana Paula Ribeiro", daAna.getCliente());
        assertEquals("Encomenda · Festa da Ana", daAna.getDescricao());
        assertEquals(LocalDate.of(2026, 12, 2), daAna.getVencimento());
        assertEquals(new BigDecimal("90.00"), daAna.getSaldo());
        assertEquals("Pix", daAna.getUltimoRecebimento().formaPagamento());
        assertEquals(LocalDate.of(2026, 11, 27), dao.buscarPorPedido(torta.getIdPedido()).getVencimento());
        assertNull(dao.buscarPorPedido(99));
    }

    @Test
    void valorRecebidoPeloFinanceiroViraPagamentoDoPedido() {
        Pedido bolo = pedido("Ana Paula Ribeiro", "180.00", AGORA.plusDays(2), null);

        service.registrarRecebimento(bolo.getIdPedido(), new BigDecimal("100.00"), "Pix");
        ContaReceber quitada = service.registrarRecebimento(bolo.getIdPedido(), new BigDecimal("80.00"), "Cartão de débito");

        List<Pagamento> doPedido = pagamentosDAO.listarPorPedido(bolo.getIdPedido());
        assertEquals(List.of(TipoPagamento.SINAL, TipoPagamento.QUITACAO),
                doPedido.stream().map(Pagamento::getTipoPagamento).toList());
        assertEquals(FormaPagamento.CARTAO_DEBITO, doPedido.get(1).getFormaPagamento());
        assertEquals(SituacaoConta.PAGA, quitada.getSituacao());
        assertEquals(SituacaoConta.PAGA, dao.buscarPorId(bolo.getIdPedido()).getSituacao());
    }

    @Test
    void contaDoPedidoDeEntregaSomaATaxaDeEntregaCobrada() {
        Map<Integer, BigDecimal> taxas = new HashMap<>();
        Clock relogio = Clock.fixed(ZonedDateTime.of(AGORA, FUSO).toInstant(), FUSO);
        PagamentoService comEntregas = new PagamentoService(pagamentosDAO, pedidos, TaxasDePagamento::padrao,
                taxas::get, relogio);
        ContaReceberPelosPedidosDAO comTaxa = new ContaReceberPelosPedidosDAO(pedidos::listarPedidos,
                pagamentosDAO::listarTodos,
                (idPedido, valor, forma, tipo) -> comEntregas.registrar(idPedido, valor, forma, tipo, null),
                taxas::get);
        Pedido bolo = pedido("Ana Paula Ribeiro", "180.00", AGORA.plusDays(2), null);
        Pedido torta = pedido("Carlos Menezes", "95.00", AGORA.plusDays(1), null);
        taxas.put(bolo.getIdPedido(), new BigDecimal("15.00"));

        assertEquals(new BigDecimal("195.00"), comTaxa.buscarPorPedido(bolo.getIdPedido()).getSaldo());
        assertEquals(new BigDecimal("95.00"), comTaxa.buscarPorPedido(torta.getIdPedido()).getSaldo());

        ContaReceber quitada = new ContaReceberService(comTaxa, relogio)
                .registrarRecebimento(bolo.getIdPedido(), new BigDecimal("195.00"), "Pix");
        assertEquals(SituacaoConta.PAGA, quitada.getSituacao());
        assertEquals(TipoPagamento.INTEGRAL, pagamentosDAO.listarPorPedido(bolo.getIdPedido()).get(0).getTipoPagamento());
    }

    @Test
    void pagamentoDoTotalDeUmaVezEhIntegral() {
        Pedido torta = pedido("Carlos Menezes", "95.00", AGORA.plusDays(1), null);

        service.registrarRecebimento(torta.getIdPedido(), new BigDecimal("95.00"), "Dinheiro");

        assertEquals(TipoPagamento.INTEGRAL, pagamentosDAO.listarPorPedido(torta.getIdPedido()).get(0).getTipoPagamento());
    }

    @Test
    void pedidoCanceladoEhContaCanceladaEContaAvulsaOuFormaForaDosPedidosSaoRecusadas() {
        Pedido bolo = pedido("Ana Paula Ribeiro", "180.00", AGORA.plusDays(2), null);
        Pedido cancelado = pedido("Carlos Menezes", "95.00", AGORA.plusDays(1), null);
        cancelado.cancelar();

        assertEquals(SituacaoConta.CANCELADA, dao.buscarPorId(cancelado.getIdPedido()).getSituacao());
        assertEquals("A forma \"Transferência\" não é aceita nos pedidos: use dinheiro, Pix, cartão de crédito, "
                        + "cartão de débito ou boleto.",
                assertThrows(RegraDeNegocioException.class, () -> service.registrarRecebimento(bolo.getIdPedido(),
                        BigDecimal.TEN, "Transferência")).getMessage());
        assertEquals(List.of(), pagamentosDAO.listarPorPedido(bolo.getIdPedido()));
        assertThrows(RegraDeNegocioException.class, () -> service.gerarParaPedido(50, "Ana", "Bolo",
                BigDecimal.TEN, AGORA.toLocalDate()));
    }
}

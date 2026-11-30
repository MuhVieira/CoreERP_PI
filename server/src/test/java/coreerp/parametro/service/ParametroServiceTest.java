package coreerp.parametro.service;

import coreerp.pagamento.FormaPagamento;
import coreerp.pagamento.TipoPagamento;
import coreerp.pagamento.dao.PagamentoEmMemoriaDAO;
import coreerp.pagamento.model.Pagamento;
import coreerp.pagamento.service.PagamentoService;
import coreerp.pagamento.service.TaxasDePagamento;
import java.time.Instant;
import java.time.ZoneId;
import coreerp.cliente.model.Cliente;
import coreerp.comum.RegraDeNegocioException;
import coreerp.parametro.dao.ParametrosEmMemoriaDAO;
import coreerp.pedido.dao.PedidoEmMemoriaDAO;
import coreerp.pedido.FormaEntrega;
import coreerp.pedido.TipoPedido;
import coreerp.pedido.model.ItemPedido;
import coreerp.pedido.model.Pedido;
import coreerp.pedido.service.PagamentosDoPedido;
import coreerp.pedido.service.PedidoService;
import coreerp.pedido.service.ProducaoDoPedido;
import coreerp.producao.model.FaltaInsumo;
import coreerp.usuario.Papel;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.service.CenarioDeUsuarios;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ParametroServiceTest {

    private static final ProducaoDoPedido SEM_FALTAS = new ProducaoDoPedido() {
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

    private CenarioDeUsuarios usuarios;
    private ParametrosEmMemoriaDAO dao;
    private ParametroService service;
    private Funcionario gerente;
    private Funcionario atendente;

    @BeforeEach
    void prepararDados() {
        usuarios = new CenarioDeUsuarios();
        gerente = usuarios.gravar("José Almeida", "jose", "senha-do-jose", Papel.ADMINISTRATIVO);
        atendente = usuarios.gravar("Leonor Martins", "leonor", "senha-da-leonor", Papel.OPERACIONAL);
        dao = new ParametrosEmMemoriaDAO();
        service = new ParametroService(dao, usuarios.dao);
    }

    @Test
    void semMudancaUsaOSinalDe50PorCentoEmTodaEncomenda() {
        assertEquals(0, new BigDecimal("50").compareTo(service.parametrosDoPedido().percentualSinal()));
        assertEquals(0, service.parametrosDoPedido().valorMinimoGrandeEncomenda().signum());
    }

    @Test
    void gerenteMudaOPercentualDoSinal() {
        service.alterarPercentualSinal(gerente.getIdFuncionario(), new BigDecimal("30"));

        assertEquals(0, new BigDecimal("30").compareTo(service.parametrosDoPedido().percentualSinal()));
        assertEquals(0, new BigDecimal("30").compareTo(dao.buscarPercentualSinal()));
    }

    @Test
    void superAdminTambemMudaOPercentual() {
        service.alterarPercentualSinal(usuarios.lucas.getIdFuncionario(), new BigDecimal("40.5"));

        assertEquals(0, new BigDecimal("40.5").compareTo(service.parametrosDoPedido().percentualSinal()));
    }

    @Test
    void operacionalOuDesconhecidoNaoMudaOPercentual() {
        assertThrows(RegraDeNegocioException.class,
                () -> service.alterarPercentualSinal(atendente.getIdFuncionario(), new BigDecimal("10")));
        assertThrows(RegraDeNegocioException.class,
                () -> service.alterarPercentualSinal(999, new BigDecimal("10")));
        assertNull(dao.buscarPercentualSinal());
    }

    @Test
    void recusaPercentualVazioForaDeZeroACemOuComMaisDeDuasCasas() {
        int id = gerente.getIdFuncionario();

        assertThrows(RegraDeNegocioException.class, () -> service.alterarPercentualSinal(id, null));
        assertThrows(RegraDeNegocioException.class, () -> service.alterarPercentualSinal(id, new BigDecimal("-1")));
        assertThrows(RegraDeNegocioException.class, () -> service.alterarPercentualSinal(id, new BigDecimal("100.01")));
        assertThrows(RegraDeNegocioException.class, () -> service.alterarPercentualSinal(id, new BigDecimal("33.333")));
        assertNull(dao.buscarPercentualSinal());
    }

    @Test
    void pedidoServiceUsaOPercentualNovoSemReiniciar() {
        PedidoService pedidos = new PedidoService(new PedidoEmMemoriaDAO(), idPedido -> BigDecimal.ZERO,
                SEM_FALTAS, service::parametrosDoPedido, usuarios.dao, Clock.systemDefaultZone());
        Pedido encomenda = pedidos.registrar(encomendaDe("200.00"));

        assertEquals(new BigDecimal("100.00"), pedidos.calcularSinalMinimo(encomenda));

        service.alterarPercentualSinal(gerente.getIdFuncionario(), new BigDecimal("30"));

        assertEquals(new BigDecimal("60.00"), pedidos.calcularSinalMinimo(encomenda));
    }

    private static Pedido encomendaDe(String preco) {
        Pedido pedido = new Pedido();
        pedido.setCliente(new Cliente("Ana Paula Ribeiro", "32165498791", LocalDate.of(1990, 4, 12)));
        pedido.setTipoPedido(TipoPedido.ENCOMENDA);
        pedido.setFormaEntrega(FormaEntrega.RETIRADA);
        pedido.setDataHoraEntrega(LocalDateTime.of(2030, 1, 10, 14, 0));
        pedido.adicionarItem(new ItemPedido(1, 1, new BigDecimal(preco)));
        return pedido;
    }

    @Test
    void gerenteMudaOValorDaGrandeEncomendaEOPedidoPassaAUsarONovo() {
        service.alterarValorMinimoGrandeEncomenda(gerente.getIdFuncionario(), new BigDecimal("300"));

        assertEquals(new BigDecimal("300.00"), service.parametrosDoPedido().valorMinimoGrandeEncomenda());
        assertEquals(0, new BigDecimal("50").compareTo(service.parametrosDoPedido().percentualSinal()));
        assertEquals("Só um usuário Administrativo pode alterar o valor da grande encomenda.",
                assertThrows(RegraDeNegocioException.class, () -> service.alterarValorMinimoGrandeEncomenda(
                        atendente.getIdFuncionario(), BigDecimal.TEN)).getMessage());
        assertThrows(RegraDeNegocioException.class,
                () -> service.alterarValorMinimoGrandeEncomenda(gerente.getIdFuncionario(), new BigDecimal("-1")));
        assertThrows(RegraDeNegocioException.class,
                () -> service.alterarValorMinimoGrandeEncomenda(gerente.getIdFuncionario(), new BigDecimal("1.001")));
        assertThrows(RegraDeNegocioException.class,
                () -> service.alterarValorMinimoGrandeEncomenda(gerente.getIdFuncionario(), null));
        assertEquals(new BigDecimal("300.00"), service.parametrosDoPedido().valorMinimoGrandeEncomenda());
    }

    @Test
    void taxasComecamNoPadraoEOGerenteMudaUmaForma() {
        assertEquals(TaxasDePagamento.padrao(), service.taxasDePagamento());

        service.alterarTaxaDePagamento(gerente.getIdFuncionario(), FormaPagamento.PIX, new BigDecimal("0.99"));

        assertEquals(new BigDecimal("0.99"), service.taxasDePagamento().percentualDe(FormaPagamento.PIX));
        assertEquals(new BigDecimal("3.5"), service.taxasDePagamento().percentualDe(FormaPagamento.CARTAO_CREDITO));
        assertEquals("A taxa de Pix deve ficar entre 0 e 100%.", assertThrows(RegraDeNegocioException.class,
                () -> service.alterarTaxaDePagamento(gerente.getIdFuncionario(), FormaPagamento.PIX,
                        new BigDecimal("101"))).getMessage());
        assertThrows(RegraDeNegocioException.class, () -> service.alterarTaxaDePagamento(
                atendente.getIdFuncionario(), FormaPagamento.PIX, BigDecimal.ONE));
        assertThrows(RegraDeNegocioException.class, () -> service.alterarTaxaDePagamento(
                gerente.getIdFuncionario(), null, BigDecimal.ONE));
    }

    @Test
    void pagamentoUsaATaxaNovaSemReiniciar() {
        PedidoEmMemoriaDAO pedidos = new PedidoEmMemoriaDAO();
        PagamentoService pagamentos = new PagamentoService(new PagamentoEmMemoriaDAO(), pedidos,
                service::taxasDePagamento, Clock.fixed(Instant.parse("2026-11-30T15:00:00Z"), ZoneId.of("America/Sao_Paulo")));
        Pedido pedido = new Pedido();
        pedido.setCliente(new Cliente("Ana Paula Ribeiro", "32165498791", null));
        pedido.setTipoPedido(TipoPedido.BALCAO);
        pedido.setFormaEntrega(FormaEntrega.RETIRADA);
        pedido.setDataHoraPedido(LocalDateTime.of(2026, 11, 30, 11, 0));
        pedido.adicionarItem(new ItemPedido(1, 1, new BigDecimal("200.00")));
        pedidos.salvar(pedido);

        service.alterarTaxaDePagamento(gerente.getIdFuncionario(), FormaPagamento.PIX, new BigDecimal("1"));
        Pagamento pago = pagamentos.registrar(pedido.getIdPedido(), new BigDecimal("100.00"), FormaPagamento.PIX,
                TipoPagamento.SINAL, null);

        assertEquals(new BigDecimal("99.00"), pago.getValorLiquido());
    }
}

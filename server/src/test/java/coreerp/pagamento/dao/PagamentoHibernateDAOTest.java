package coreerp.pagamento.dao;

import coreerp.pagamento.FormaPagamento;
import coreerp.pagamento.TipoPagamento;
import coreerp.pagamento.model.Pagamento;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes do {@link PagamentoHibernateDAO} com banco H2 em memória: cada teste começa com um banco
 * novo, criado pela entidade do pagamento.
 */
class PagamentoHibernateDAOTest {

    private static final LocalDateTime MANHA = LocalDateTime.of(2026, 11, 27, 9, 0);

    private SessionFactory sessionFactory;
    private PagamentoDAO dao;

    @BeforeEach
    void prepararBanco() {
        Configuration configuracao = new Configuration();
        configuracao.addAnnotatedClass(Pagamento.class);
        configuracao.setProperty("hibernate.connection.driver_class", "org.h2.Driver");
        configuracao.setProperty("hibernate.connection.url",
                "jdbc:h2:mem:pagamento_teste_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
        configuracao.setProperty("hibernate.connection.username", "sa");
        configuracao.setProperty("hibernate.connection.password", "");
        configuracao.setProperty("hibernate.hbm2ddl.auto", "create-drop");
        sessionFactory = configuracao.buildSessionFactory();
        dao = new PagamentoHibernateDAO(sessionFactory);
    }

    @AfterEach
    void encerrar() {
        sessionFactory.close();
    }

    private static Pagamento pagamento(int idPedido, String valor, FormaPagamento forma, String percentual,
                                       TipoPagamento tipo, LocalDateTime quando) {
        return new Pagamento(idPedido, new BigDecimal(valor), forma, tipo, new BigDecimal(percentual), quando);
    }

    @Test
    void gravaELeOPagamentoComATaxaEOValorLiquido() {
        Pagamento credito = pagamento(3, "153.00", FormaPagamento.CARTAO_CREDITO, "3.5",
                TipoPagamento.QUITACAO, MANHA);

        dao.salvar(credito);
        List<Pagamento> lidos = dao.listarPorPedido(3);

        assertTrue(credito.getIdPagamento() > 0);
        assertEquals(1, lidos.size());
        Pagamento lido = lidos.get(0);
        assertEquals(credito.getIdPagamento(), lido.getIdPagamento());
        assertEquals(new BigDecimal("153.00"), lido.getValorPago());
        assertEquals(new BigDecimal("5.36"), lido.getTaxaAplicada());
        assertEquals(new BigDecimal("147.64"), lido.getValorLiquido());
        assertEquals(FormaPagamento.CARTAO_CREDITO, lido.getFormaPagamento());
        assertEquals(TipoPagamento.QUITACAO, lido.getTipoPagamento());
        assertEquals(MANHA, lido.getDataHoraPagamento());
    }

    @Test
    void listaSoOsPagamentosDoPedidoPelaDataEHora() {
        dao.salvar(pagamento(7, "112.40", FormaPagamento.PIX, "0", TipoPagamento.QUITACAO, MANHA.plusDays(4)));
        dao.salvar(pagamento(8, "419.50", FormaPagamento.BOLETO, "1", TipoPagamento.SINAL, MANHA));
        dao.salvar(pagamento(7, "112.40", FormaPagamento.PIX, "0", TipoPagamento.SINAL, MANHA));

        List<Pagamento> doPedido7 = dao.listarPorPedido(7);

        assertEquals(List.of(TipoPagamento.SINAL, TipoPagamento.QUITACAO),
                doPedido7.stream().map(Pagamento::getTipoPagamento).toList());
        assertTrue(doPedido7.stream().allMatch(p -> p.getIdPedido() == 7));
    }

    @Test
    void pedidoSemPagamentoDevolveListaVazia() {
        assertTrue(dao.listarPorPedido(42).isEmpty());
    }
}

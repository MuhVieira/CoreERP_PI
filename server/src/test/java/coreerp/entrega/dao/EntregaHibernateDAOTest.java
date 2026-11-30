package coreerp.entrega.dao;

import coreerp.comum.RegraDeNegocioException;
import coreerp.entrega.model.Entrega;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * O {@link EntregaHibernateDAO} com banco H2 em memória: grava, completa a saída, apaga e recusa a
 * segunda entrega do mesmo pedido.
 */
class EntregaHibernateDAOTest {

    private SessionFactory fabrica;
    private EntregaDAO dao;

    @BeforeEach
    void prepararBanco() {
        Configuration configuracao = new Configuration();
        configuracao.addAnnotatedClass(Entrega.class);
        configuracao.setProperty("hibernate.connection.driver_class", "org.h2.Driver");
        configuracao.setProperty("hibernate.connection.url", "jdbc:h2:mem:entrega_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
        configuracao.setProperty("hibernate.connection.username", "sa");
        configuracao.setProperty("hibernate.connection.password", "");
        configuracao.setProperty("hibernate.hbm2ddl.auto", "create-drop");
        fabrica = configuracao.buildSessionFactory();
        dao = new EntregaHibernateDAO(fabrica);
    }

    @AfterEach
    void encerrar() {
        fabrica.close();
    }

    @Test
    void gravaCompletaASaidaEApaga() {
        Entrega entrega = new Entrega(8, "Diego", new BigDecimal("9.00"), new BigDecimal("14.00"));
        dao.salvar(entrega);
        assertTrue(entrega.getIdEntrega() > 0);

        entrega.registrarSaida("Rafael", new BigDecimal("10.00"), new BigDecimal("14.00"), LocalDateTime.of(2026, 11, 30, 15, 0));
        dao.atualizar(entrega);

        Entrega lida = dao.buscarPorPedido(8);
        assertEquals("Rafael", lida.getEntregador());
        assertEquals(new BigDecimal("10.00"), lida.getCustoEntrega());
        assertEquals(LocalDateTime.of(2026, 11, 30, 15, 0), lida.getDataHoraSaida());
        assertEquals(1, dao.listarTodas().size());

        dao.remover(entrega.getIdEntrega());
        assertNull(dao.buscarPorPedido(8));
    }

    @Test
    void segundaEntregaDoMesmoPedidoERecusada() {
        dao.salvar(new Entrega(8, "Diego", BigDecimal.ZERO, BigDecimal.ZERO));

        assertThrows(RegraDeNegocioException.class, () -> dao.salvar(new Entrega(8, "Rafael", BigDecimal.ZERO, BigDecimal.ZERO)));
        assertEquals(1, dao.listarTodas().size());
    }
}

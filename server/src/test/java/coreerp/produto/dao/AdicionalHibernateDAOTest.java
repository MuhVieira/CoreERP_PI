package coreerp.produto.dao;

import coreerp.insumo.model.Insumo;
import coreerp.produto.model.Adicional;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Testes do {@link AdicionalHibernateDAO} com banco H2 em memória: cada teste começa com um banco
 * novo, criado pelas entidades.
 */
class AdicionalHibernateDAOTest {

    private SessionFactory sessionFactory;
    private AdicionalDAO dao;
    private Insumo morango;
    private Insumo granulado;

    @BeforeEach
    void prepararDados() {
        Configuration configuracao = new Configuration();
        configuracao.addAnnotatedClass(Insumo.class);
        configuracao.addAnnotatedClass(Adicional.class);
        configuracao.setProperty("hibernate.connection.driver_class", "org.h2.Driver");
        configuracao.setProperty("hibernate.connection.url",
                "jdbc:h2:mem:adicional_teste_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
        configuracao.setProperty("hibernate.connection.username", "sa");
        configuracao.setProperty("hibernate.connection.password", "");
        configuracao.setProperty("hibernate.hbm2ddl.auto", "create-drop");
        sessionFactory = configuracao.buildSessionFactory();

        dao = new AdicionalHibernateDAO(sessionFactory);
        morango = gravarInsumo("Morango", "g", "0.02");
        granulado = gravarInsumo("Granulado", "g", "0.03");
    }

    @AfterEach
    void encerrar() {
        sessionFactory.close();
    }

    private Insumo gravarInsumo(String nome, String unidade, String custoUnitario) {
        Insumo insumo = new Insumo(nome, unidade, BigDecimal.ZERO, new BigDecimal(custoUnitario));
        EntityManager em = sessionFactory.createEntityManager();
        try {
            em.getTransaction().begin();
            em.persist(insumo);
            em.getTransaction().commit();
        } finally {
            em.close();
        }
        return insumo;
    }

    @Test
    void gravaAlteraBuscaPeloInsumoEApaga() {
        Adicional deMorango = new Adicional(morango, new BigDecimal("100.000"), new BigDecimal("6.00"));
        dao.salvar(deMorango);
        dao.salvar(new Adicional(granulado, new BigDecimal("20.000"), new BigDecimal("1.50")));

        deMorango.setPreco(new BigDecimal("7.00"));
        dao.salvar(deMorango);

        Adicional lido = dao.buscarPorInsumo(morango.getIdInsumo());
        assertEquals(deMorango.getIdAdicional(), lido.getIdAdicional());
        assertEquals(new BigDecimal("7.00"), lido.getPreco());
        assertEquals("Morango", lido.getInsumo().getNome());
        assertEquals(List.of("Morango", "Granulado"),
                dao.listarTodos().stream().map(a -> a.getInsumo().getNome()).toList());

        dao.deletar(deMorango.getIdAdicional());

        assertNull(dao.buscarPorId(deMorango.getIdAdicional()));
        assertNull(dao.buscarPorInsumo(morango.getIdInsumo()));
        assertEquals(1, dao.listarTodos().size());
    }
}

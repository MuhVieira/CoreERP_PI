package coreerp.entrega.dao;

import coreerp.entrega.model.Entrega;
import coreerp.servidor.ConfiguracaoBanco;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * O mapeamento da {@link Entrega} contra o PostgreSQL de verdade, com o {@code validate} do
 * Hibernate e os dados do {@code 03_dados.sql}. Só roda com {@code -Dcoreerp.banco.testar=true}.
 * Só lê: não grava nada no banco.
 */
@EnabledIfSystemProperty(named = "coreerp.banco.testar", matches = "true")
class EntregaHibernateDAOPostgresTest {

    private SessionFactory fabrica;
    private EntregaDAO dao;

    @BeforeEach
    void conectar() {
        ConfiguracaoBanco banco = ConfiguracaoBanco.lerDoAmbiente();
        Configuration configuracao = new Configuration();
        configuracao.addAnnotatedClass(Entrega.class);
        configuracao.setProperty("hibernate.connection.driver_class", "org.postgresql.Driver");
        configuracao.setProperty("hibernate.connection.url", banco.url());
        configuracao.setProperty("hibernate.connection.username", banco.usuario());
        configuracao.setProperty("hibernate.connection.password", banco.senha() == null ? "" : banco.senha());
        configuracao.setProperty("hibernate.hbm2ddl.auto", "validate");
        fabrica = configuracao.buildSessionFactory();
        dao = new EntregaHibernateDAO(fabrica);
    }

    @AfterEach
    void fechar() {
        fabrica.close();
    }

    @Test
    void leAsEntregasDoScriptComAQueAindaNaoSaiu() {
        Entrega primeira = dao.buscarPorPedido(1);
        Entrega combinada = dao.buscarPorPedido(8);

        assertNotNull(primeira, "a entrega do pedido 1 não está no banco: rode o 03_dados.sql");
        assertEquals("Diego Martins Pereira", primeira.getEntregador());
        assertEquals(new BigDecimal("12.00"), primeira.getTaxaCobradaCliente());
        assertNull(combinada.getDataHoraSaida());
        assertEquals(new BigDecimal("9.00"), combinada.getCustoEntrega());
        assertEquals(4, dao.listarTodas().size());
    }
}

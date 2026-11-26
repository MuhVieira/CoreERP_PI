package coreerp.fornecedor.dao;

import coreerp.fornecedor.model.Fornecedor;
import coreerp.fornecedor.model.TelefoneFornecedor;
import coreerp.fornecedor.service.FornecedorService;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes do {@link FornecedorHibernateDAO} com banco H2 em memória: cada teste
 * começa com um banco novo, criado pelas entidades.
 */
class FornecedorHibernateDAOTest {

    private SessionFactory sessionFactory;
    private FornecedorDAO dao;

    @BeforeEach
    void prepararDados() {
        Configuration configuracao = new Configuration();
        configuracao.addAnnotatedClass(Fornecedor.class);
        configuracao.addAnnotatedClass(TelefoneFornecedor.class);
        configuracao.setProperty("hibernate.connection.driver_class", "org.h2.Driver");
        configuracao.setProperty("hibernate.connection.url",
                "jdbc:h2:mem:fornecedor_teste_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
        configuracao.setProperty("hibernate.connection.username", "sa");
        configuracao.setProperty("hibernate.connection.password", "");
        configuracao.setProperty("hibernate.hbm2ddl.auto", "create-drop");
        sessionFactory = configuracao.buildSessionFactory();

        dao = new FornecedorHibernateDAO(sessionFactory);
    }

    @AfterEach
    void encerrar() {
        sessionFactory.close();
    }

    private static Fornecedor atacadista() {
        Fornecedor fornecedor = new Fornecedor("Atacadista Doce Ponto", "12345678000190", "vendas@doceponto.com.br");
        fornecedor.adicionarTelefone(new TelefoneFornecedor("1133441200"));
        fornecedor.adicionarTelefone(new TelefoneFornecedor("11998702231"));
        return fornecedor;
    }

    private static List<String> numeros(Fornecedor fornecedor) {
        return fornecedor.getTelefones().stream().map(TelefoneFornecedor::getTelefone).sorted().toList();
    }

    @Test
    void salvarDefineIdEGravaOsTelefones() {
        Fornecedor fornecedor = atacadista();

        dao.salvar(fornecedor);

        assertTrue(fornecedor.getIdFornecedor() > 0);
        Fornecedor lido = dao.buscarPorId(fornecedor.getIdFornecedor());
        assertEquals("Atacadista Doce Ponto", lido.getNome());
        assertEquals("12345678000190", lido.getCpfCnpj());
        assertEquals(List.of("1133441200", "11998702231"), numeros(lido));
    }

    @Test
    void buscarPorDocumentoEListarTodos() {
        dao.salvar(atacadista());
        dao.salvar(new Fornecedor("Feira / hortifruti local", "12345678909", null));

        assertEquals("Atacadista Doce Ponto", dao.buscarPorDocumento("12345678000190").getNome());
        assertNull(dao.buscarPorDocumento("00000000000"));
        List<Fornecedor> todos = dao.listarTodos();
        assertEquals(2, todos.size());
        assertEquals("Atacadista Doce Ponto", todos.get(0).getNome());
        assertEquals(2, todos.get(0).getTelefones().size());
    }

    @Test
    void atualizarTrocaDadosETiraTelefoneRemovido() {
        Fornecedor fornecedor = atacadista();
        dao.salvar(fornecedor);

        Fornecedor lido = dao.buscarPorId(fornecedor.getIdFornecedor());
        lido.setEmail(null);
        lido.removerTelefone(lido.getTelefones().get(0));
        dao.atualizar(lido);

        Fornecedor relido = dao.buscarPorId(fornecedor.getIdFornecedor());
        assertNull(relido.getEmail());
        assertEquals(1, relido.getTelefones().size());
    }

    @Test
    void atualizarInexistenteDaErro() {
        Fornecedor naoCadastrado = new Fornecedor("Fantasma", "12345678000190", null);
        naoCadastrado.setIdFornecedor(99);

        assertThrows(IllegalArgumentException.class, () -> dao.atualizar(naoCadastrado));
    }

    @Test
    void deletarApagaOFornecedorEOsTelefones() {
        Fornecedor fornecedor = atacadista();
        dao.salvar(fornecedor);

        dao.deletar(fornecedor.getIdFornecedor());

        assertNull(dao.buscarPorId(fornecedor.getIdFornecedor()));
        try (var em = sessionFactory.createEntityManager()) {
            assertEquals(0L, em.createQuery("SELECT COUNT(t) FROM TelefoneFornecedor t", Long.class).getSingleResult());
        }
    }

    @Test
    void serviceUsandoOBanco() {
        FornecedorService service = new FornecedorService(dao);
        Fornecedor fornecedor = new Fornecedor("Laticínios Vale Verde", "98.765.432/0001-10", null);
        fornecedor.adicionarTelefone(new TelefoneFornecedor("(11) 3877-5410"));

        service.salvar(fornecedor);

        Fornecedor lido = service.buscarPorDocumento("98765432000110");
        assertEquals(List.of("1138775410"), numeros(lido));
    }
}

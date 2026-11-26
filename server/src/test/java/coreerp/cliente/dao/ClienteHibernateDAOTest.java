package coreerp.cliente.dao;

import coreerp.cliente.model.Cliente;
import coreerp.cliente.model.Endereco;
import coreerp.cliente.model.TelefoneCliente;
import coreerp.cliente.service.ClienteService;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes do {@link ClienteHibernateDAO} com banco H2 em memória: cada teste
 * começa com um banco novo, criado pelas entidades.
 */
class ClienteHibernateDAOTest {

    private SessionFactory sessionFactory;
    private ClienteDAO dao;

    @BeforeEach
    void prepararDados() {
        Configuration configuracao = new Configuration();
        configuracao.addAnnotatedClass(Cliente.class);
        configuracao.addAnnotatedClass(Endereco.class);
        configuracao.addAnnotatedClass(TelefoneCliente.class);
        configuracao.setProperty("hibernate.connection.driver_class", "org.h2.Driver");
        configuracao.setProperty("hibernate.connection.url",
                "jdbc:h2:mem:cliente_teste_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
        configuracao.setProperty("hibernate.connection.username", "sa");
        configuracao.setProperty("hibernate.connection.password", "");
        configuracao.setProperty("hibernate.hbm2ddl.auto", "create-drop");
        sessionFactory = configuracao.buildSessionFactory();

        dao = new ClienteHibernateDAO(sessionFactory);
    }

    @AfterEach
    void encerrar() {
        sessionFactory.close();
    }

    private static Cliente ana() {
        Cliente cliente = new Cliente("Ana Paula Ribeiro", "32165498791", LocalDate.of(1990, 4, 12));
        cliente.adicionarEndereco(new Endereco("13330010", "Rua Pedro Gonçalves", "120", null,
                "Centro", "Indaiatuba", "SP"));
        cliente.adicionarEndereco(new Endereco("13334170", "Av. Presidente Vargas", "850", "Apto 42",
                "Cidade Nova", "Indaiatuba", "SP"));
        cliente.adicionarTelefone(new TelefoneCliente("19991234567"));
        cliente.adicionarTelefone(new TelefoneCliente("1938751234"));
        return cliente;
    }

    private static List<String> ceps(Cliente cliente) {
        return cliente.getEnderecos().stream().map(Endereco::getCep).toList();
    }

    private static List<String> numeros(Cliente cliente) {
        return cliente.getTelefones().stream().map(TelefoneCliente::getTelefone).toList();
    }

    @Test
    void salvarDefineIdsEGravaEnderecosETelefones() {
        Cliente cliente = ana();

        dao.salvar(cliente);

        assertTrue(cliente.getIdCliente() > 0);
        assertTrue(cliente.getEnderecos().get(0).getIdEndereco() > 0);
        Cliente lido = dao.buscarPorId(cliente.getIdCliente());
        assertEquals("Ana Paula Ribeiro", lido.getNome());
        assertEquals(LocalDate.of(1990, 4, 12), lido.getDataNascimento());
        assertEquals(List.of("13330010", "13334170"), ceps(lido));
        assertEquals("Apto 42", lido.getEnderecos().get(1).getComplemento());
        assertEquals(List.of("19991234567", "1938751234"), numeros(lido));
    }

    @Test
    void buscarPorDocumentoEListarTodosTrazemAsListas() {
        dao.salvar(ana());
        dao.salvar(new Cliente("Buffet Encanto Festas Ltda", "11222333000181", null));

        assertEquals("Ana Paula Ribeiro", dao.buscarPorDocumento("32165498791").getNome());
        assertNull(dao.buscarPorDocumento("00000000000"));
        List<Cliente> todos = dao.listarTodos();
        assertEquals(2, todos.size());
        assertEquals(2, todos.get(0).getEnderecos().size());
        assertEquals(2, todos.get(0).getTelefones().size());
        assertTrue(todos.get(1).getEnderecos().isEmpty());
    }

    @Test
    void atualizarTrocaDadosETiraEnderecoETelefoneRemovidos() {
        Cliente cliente = ana();
        dao.salvar(cliente);

        Cliente lido = dao.buscarPorId(cliente.getIdCliente());
        lido.setNome("Ana Paula Ribeiro Souza");
        lido.removerEndereco(lido.getEnderecos().get(0));
        lido.removerTelefone(lido.getTelefones().get(1));
        lido.adicionarTelefone(new TelefoneCliente("19990001111"));
        dao.atualizar(lido);

        Cliente relido = dao.buscarPorId(cliente.getIdCliente());
        assertEquals("Ana Paula Ribeiro Souza", relido.getNome());
        assertEquals(List.of("13334170"), ceps(relido));
        assertEquals(List.of("19991234567", "19990001111"), numeros(relido));
    }

    @Test
    void atualizarInexistenteDaErro() {
        Cliente naoCadastrado = new Cliente("Fantasma", "32165498791", null);
        naoCadastrado.setIdCliente(99);

        assertThrows(IllegalArgumentException.class, () -> dao.atualizar(naoCadastrado));
    }

    @Test
    void deletarApagaClienteEnderecosETelefones() {
        Cliente cliente = ana();
        dao.salvar(cliente);

        dao.deletar(cliente.getIdCliente());

        assertNull(dao.buscarPorId(cliente.getIdCliente()));
        try (var em = sessionFactory.createEntityManager()) {
            assertEquals(0L, em.createQuery("SELECT COUNT(e) FROM Endereco e", Long.class).getSingleResult());
            assertEquals(0L, em.createQuery("SELECT COUNT(t) FROM TelefoneCliente t", Long.class).getSingleResult());
        }
    }

    @Test
    void serviceUsandoOBanco() {
        ClienteService service = new ClienteService(dao);
        Cliente cliente = new Cliente("Carlos Eduardo Menezes", "456.123.789-55", null);
        cliente.adicionarEndereco(new Endereco("13338-100", "Rua das Acácias", "45", "",
                "Jardim Esplanada", "Indaiatuba", "sp"));
        cliente.adicionarTelefone(new TelefoneCliente("(19) 99876-5432"));

        service.salvar(cliente);

        Cliente lido = service.buscarPorDocumento("45612378955");
        assertEquals(List.of("13338100"), ceps(lido));
        assertEquals("SP", lido.getEnderecos().get(0).getUf());
        assertEquals(List.of("19998765432"), numeros(lido));
    }
}

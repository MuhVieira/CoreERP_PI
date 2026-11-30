package coreerp.cliente.remoto;

import coreerp.cliente.ClienteDTO;
import coreerp.cliente.EnderecoDTO;
import coreerp.cliente.NovoClienteDTO;
import coreerp.cliente.NovoEnderecoDTO;
import coreerp.cliente.dao.ClienteHibernateDAO;
import coreerp.cliente.model.Cliente;
import coreerp.cliente.model.Endereco;
import coreerp.cliente.model.TelefoneCliente;
import coreerp.cliente.service.ClienteService;
import coreerp.comum.RegraDeNegocioException;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * O {@link ClienteRemotoImpl} sobre o {@link ClienteHibernateDAO} com banco H2 em memória: o
 * cliente lido fica fora do {@code EntityManager}, então o endereço novo é gravado pelo
 * {@code merge} da atualização.
 */
class ClienteRemotoComBancoTest {

    private SessionFactory sessionFactory;
    private ClienteRemotoImpl remoto;

    @BeforeEach
    void prepararBanco() {
        Configuration configuracao = new Configuration();
        configuracao.addAnnotatedClass(Cliente.class);
        configuracao.addAnnotatedClass(Endereco.class);
        configuracao.addAnnotatedClass(TelefoneCliente.class);
        configuracao.setProperty("hibernate.connection.driver_class", "org.h2.Driver");
        configuracao.setProperty("hibernate.connection.url",
                "jdbc:h2:mem:cliente_remoto_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
        configuracao.setProperty("hibernate.connection.username", "sa");
        configuracao.setProperty("hibernate.connection.password", "");
        configuracao.setProperty("hibernate.hbm2ddl.auto", "create-drop");
        sessionFactory = configuracao.buildSessionFactory();
        remoto = new ClienteRemotoImpl(new ClienteService(new ClienteHibernateDAO(sessionFactory)), List::of,
                Clock.systemDefaultZone());
    }

    @AfterEach
    void encerrar() {
        sessionFactory.close();
    }

    @Test
    void clienteCadastradoRecebeOsEnderecosDaEntregaNoBanco() {
        ClienteDTO beatriz = remoto.cadastrar(new NovoClienteDTO("Beatriz Santos", "45612378955", "(19) 99876-5432"));

        EnderecoDTO primeiro = remoto.adicionarEndereco(beatriz.id(), new NovoEnderecoDTO("13330-010",
                "Rua Pedro Gonçalves", "120", null, "Centro", "Indaiatuba", "SP"));
        EnderecoDTO segundo = remoto.adicionarEndereco(beatriz.id(), new NovoEnderecoDTO("13334170",
                "Av. Presidente Vargas", "850", "Apto 42", "Cidade Nova", "Indaiatuba", "SP"));

        assertTrue(primeiro.id() > 0);
        assertTrue(segundo.id() > primeiro.id());
        assertEquals("Apto 42", segundo.complemento());
        ClienteDTO lida = remoto.listarClientes().get(0);
        assertEquals(List.of(primeiro, segundo), lida.enderecos());
        assertEquals(List.of("19998765432"), lida.telefones());
    }

    @Test
    void enderecoRecusadoNaoFicaGravado() {
        ClienteDTO beatriz = remoto.cadastrar(new NovoClienteDTO("Beatriz Santos", "45612378955", "19998765432"));

        assertThrows(RegraDeNegocioException.class, () -> remoto.adicionarEndereco(beatriz.id(),
                new NovoEnderecoDTO("13330010", "Rua A", "1", null, "Centro", "Indaiatuba", "S")));

        assertEquals(List.of(), remoto.listarClientes().get(0).enderecos());
    }
}

package coreerp.cliente.dao;

import coreerp.cliente.model.Cliente;
import coreerp.comum.RegraDeNegocioException;
import coreerp.servidor.ConfiguracaoBanco;
import coreerp.servidor.Persistencia;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes do {@link ClienteHibernateDAO} contra o PostgreSQL de verdade, com os dados do
 * {@code 03_dados.sql}. Só rodam com {@code -Dcoreerp.banco.testar=true}. Não alteram o
 * banco: a única gravação é recusada e desfeita.
 */
@EnabledIfSystemProperty(named = "coreerp.banco.testar", matches = "true")
class ClienteHibernateDAOPostgresTest {

    private Persistencia persistencia;
    private ClienteDAO dao;

    @BeforeEach
    void conectar() {
        persistencia = Persistencia.conectar(ConfiguracaoBanco.lerDoAmbiente());
        dao = new ClienteHibernateDAO(persistencia.fabrica());
    }

    @AfterEach
    void fechar() {
        persistencia.close();
    }

    @Test
    void leClienteComDoisEnderecosEDoisTelefones() {
        Cliente ana = dao.buscarPorDocumento("32165498791");

        assertNotNull(ana, "a Ana não está no banco: rode o 03_dados.sql");
        assertEquals(2, ana.getEnderecos().size());
        assertEquals("13330010", ana.getEnderecos().get(0).getCep());
        assertEquals(2, ana.getTelefones().size());
        assertFalse(dao.listarTodos().isEmpty());
    }

    @Test
    void naoExcluiClienteComPedidos() {
        Cliente ana = dao.buscarPorDocumento("32165498791");

        assertThrows(RegraDeNegocioException.class, () -> dao.deletar(ana.getIdCliente()));
        assertNotNull(dao.buscarPorId(ana.getIdCliente()));
    }
}

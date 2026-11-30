package coreerp.lgpd.remoto;

import coreerp.cliente.model.Cliente;
import coreerp.cliente.model.Endereco;
import coreerp.cliente.model.TelefoneCliente;
import coreerp.comum.RegraDeNegocioException;
import coreerp.lgpd.ClienteAnonimizadoDTO;
import coreerp.usuario.Papel;
import coreerp.usuario.dao.FuncionarioHibernateDAO;
import coreerp.usuario.model.Cargo;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.model.LogAuditoria;
import coreerp.usuario.model.Setor;
import coreerp.usuario.model.TelefoneFuncionario;
import coreerp.usuario.service.ConferenciaDePapel;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LgpdRemotoImplTest {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final Clock RELOGIO = Clock.fixed(LocalDateTime.of(2026, 11, 30, 21, 0).atZone(FUSO).toInstant(), FUSO);

    private SessionFactory banco;
    private LgpdRemotoImpl remoto;
    private Funcionario ana;
    private Funcionario jose;
    private int idCliente;
    private int idEndereco;

    @BeforeEach
    void preparar() {
        Configuration c = new Configuration();
        for (Class<?> classe : List.of(Setor.class, Cargo.class, Funcionario.class, TelefoneFuncionario.class,
                LogAuditoria.class, Cliente.class, Endereco.class, TelefoneCliente.class)) {
            c.addAnnotatedClass(classe);
        }
        c.setProperty("hibernate.connection.driver_class", "org.h2.Driver");
        c.setProperty("hibernate.connection.url", "jdbc:h2:mem:lgpd_remoto_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
        c.setProperty("hibernate.connection.username", "sa");
        c.setProperty("hibernate.connection.password", "");
        c.setProperty("hibernate.hbm2ddl.auto", "create-drop");
        banco = c.buildSessionFactory();

        EntityManager em = banco.createEntityManager();
        em.getTransaction().begin();
        Setor setor = new Setor("Administração");
        Cargo cargo = new Cargo("Gerente", new BigDecimal("4000.00"));
        em.persist(setor);
        em.persist(cargo);
        ana = funcionario(em, setor, cargo, "Ana", "52998224725", "ana", Papel.ADMINISTRATIVO);
        jose = funcionario(em, setor, cargo, "José", "11144477735", "jose", Papel.OPERACIONAL);
        Cliente mariana = new Cliente("Mariana Souza", "32165498791", LocalDate.of(1992, 4, 10));
        mariana.adicionarTelefone(new TelefoneCliente("11987654321"));
        mariana.adicionarTelefone(new TelefoneCliente("1133334444"));
        Endereco casa = new Endereco("01310100", "Avenida Paulista", "1000", "apto 52", "Bela Vista", "São Paulo", "SP");
        mariana.adicionarEndereco(casa);
        em.persist(mariana);
        em.getTransaction().commit();
        em.close();
        idCliente = mariana.getIdCliente();
        idEndereco = casa.getIdEndereco();

        remoto = new LgpdRemotoImpl(banco, new ConferenciaDePapel(new FuncionarioHibernateDAO(banco)), RELOGIO);
    }

    private static Funcionario funcionario(EntityManager em, Setor setor, Cargo cargo, String nome, String cpf,
                                           String login, Papel papel) {
        Funcionario f = new Funcionario(nome, cpf, login + "@saboremagia.com.br", LocalDate.of(1990, 1, 1),
                LocalDate.of(2022, 1, 1), login, papel);
        f.setSetor(setor);
        f.setCargo(cargo);
        f.setSenhaHash("x");
        em.persist(f);
        return f;
    }

    @AfterEach
    void fechar() {
        banco.close();
    }

    @Test
    void administrativoAnonimizaMantendoOEnderecoEGravandoNaAuditoria() {
        ClienteAnonimizadoDTO r = remoto.anonimizarCliente(ana.getIdFuncionario(), idCliente);

        assertEquals(new ClienteAnonimizadoDTO(idCliente, "Cliente anonimizado #" + idCliente, 2, 1), r);
        EntityManager em = banco.createEntityManager();
        try {
            Cliente c = em.find(Cliente.class, idCliente);
            assertEquals("Cliente anonimizado #" + idCliente, c.getNome());
            assertEquals("9" + String.format("%013d", idCliente), c.getCpfCnpj());
            assertNull(c.getDataNascimento());
            assertTrue(c.getTelefones().isEmpty());
            Endereco e = c.getEnderecos().getFirst();
            assertEquals(idEndereco, e.getIdEndereco());
            assertEquals(List.of("01310000", "Endereço anonimizado", "S/N", "São Paulo", "SP"),
                    List.of(e.getCep(), e.getRua(), e.getNumero(), e.getCidade(), e.getUf()));
            assertNull(e.getComplemento());
            assertEquals(0L, em.createQuery("SELECT COUNT(t) FROM TelefoneCliente t", Long.class).getSingleResult());
        } finally {
            em.close();
        }
        assertEquals(List.of("Anonimizou os dados pessoais do cliente #" + idCliente + " (LGPD)"), log());
    }

    @Test
    void operacionalNaoAnonimiza() {
        assertEquals("Só um usuário Administrativo pode anonimizar clientes.", assertThrows(RegraDeNegocioException.class,
                () -> remoto.anonimizarCliente(jose.getIdFuncionario(), idCliente)).getMessage());

        assertEquals("Mariana Souza", nome());
        assertTrue(log().isEmpty());
    }

    @Test
    void clienteJaAnonimizadoNaoGravaDeNovo() {
        remoto.anonimizarCliente(ana.getIdFuncionario(), idCliente);

        assertEquals("O cliente #" + idCliente + " já foi anonimizado.", assertThrows(RegraDeNegocioException.class,
                () -> remoto.anonimizarCliente(ana.getIdFuncionario(), idCliente)).getMessage());
        assertEquals(1, log().size());
    }

    @Test
    void clienteQueNaoExisteAvisa() {
        assertEquals("O cliente #999 não foi encontrado.", assertThrows(RegraDeNegocioException.class,
                () -> remoto.anonimizarCliente(ana.getIdFuncionario(), 999)).getMessage());
    }

    private String nome() {
        EntityManager em = banco.createEntityManager();
        try {
            return em.find(Cliente.class, idCliente).getNome();
        } finally {
            em.close();
        }
    }

    private List<String> log() {
        EntityManager em = banco.createEntityManager();
        try {
            return em.createQuery("SELECT l.acaoRealizada FROM LogAuditoria l ORDER BY l.idLog", String.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }
}

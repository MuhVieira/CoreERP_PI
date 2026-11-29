package coreerp.usuario.dao;

import coreerp.comum.RegraDeNegocioException;
import coreerp.usuario.Papel;
import coreerp.usuario.model.Cargo;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.model.TelefoneFuncionario;
import coreerp.usuario.model.LogAuditoria;
import coreerp.usuario.model.Setor;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes do {@link FuncionarioHibernateDAO} com banco H2 em memória: cada teste começa com um
 * banco novo, criado pelas entidades, com dois setores e dois cargos.
 */
class FuncionarioHibernateDAOTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 25, 14, 30);

    private SessionFactory sessionFactory;
    private FuncionarioDAO dao;
    private Setor atendimento;
    private Cargo atendente;

    @BeforeEach
    void prepararBanco() {
        Configuration configuracao = new Configuration();
        configuracao.addAnnotatedClass(Setor.class);
        configuracao.addAnnotatedClass(Cargo.class);
        configuracao.addAnnotatedClass(Funcionario.class);
        configuracao.addAnnotatedClass(TelefoneFuncionario.class);
        configuracao.addAnnotatedClass(LogAuditoria.class);
        configuracao.setProperty("hibernate.connection.driver_class", "org.h2.Driver");
        configuracao.setProperty("hibernate.connection.url",
                "jdbc:h2:mem:funcionario_teste_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
        configuracao.setProperty("hibernate.connection.username", "sa");
        configuracao.setProperty("hibernate.connection.password", "");
        configuracao.setProperty("hibernate.hbm2ddl.auto", "create-drop");
        sessionFactory = configuracao.buildSessionFactory();

        atendimento = new Setor("Atendimento");
        atendente = new Cargo("Atendente", new BigDecimal("1900.00"));
        sessionFactory.inTransaction(sessao -> {
            sessao.persist(new Setor("Produção"));
            sessao.persist(atendimento);
            sessao.persist(new Cargo("Confeiteira Chefe", new BigDecimal("3800.00")));
            sessao.persist(atendente);
        });

        dao = new FuncionarioHibernateDAO(sessionFactory);
    }

    @AfterEach
    void encerrar() {
        sessionFactory.close();
    }

    private Funcionario funcionario(String nome, String cpf, String login, Papel papel) {
        Funcionario f = new Funcionario(nome, cpf, login + "@saboremagia.com.br",
                LocalDate.of(1995, 3, 10), LocalDate.of(2024, 1, 8), login, papel);
        f.setSetor(atendimento);
        f.setCargo(atendente);
        f.setSenhaHash("pbkdf2_sha256$1000$sal$hash");
        return f;
    }

    private Funcionario cadastrarLucas() {
        Funcionario lucas = funcionario("Lucas", "11111111111", "lucas", Papel.SUPER_ADMIN);
        dao.cadastrar(lucas, new LogAuditoria(lucas, "Primeiro Super Admin", "funcionario", AGORA));
        return lucas;
    }

    private long linhasDoLog() {
        return sessionFactory.fromSession(sessao ->
                sessao.createQuery("SELECT COUNT(l) FROM LogAuditoria l", Long.class).getSingleResult());
    }

    @Test
    void cadastrarGravaOFuncionarioEOLogJuntos() {
        Funcionario lucas = cadastrarLucas();
        Funcionario leonor = funcionario("Leonor", "22222222222", "leonor", Papel.OPERACIONAL);

        dao.cadastrar(leonor, new LogAuditoria(lucas, "Cadastrou o usuário leonor", "funcionario", AGORA));

        assertTrue(leonor.getIdFuncionario() > 0);
        Funcionario lida = dao.buscarPorId(leonor.getIdFuncionario());
        assertEquals("Leonor", lida.getNome());
        assertEquals("Atendimento", lida.getSetor().getNome());
        assertEquals("Atendente", lida.getCargo().getNome());
        assertEquals(Papel.OPERACIONAL, lida.getPapel());
        assertEquals(2, linhasDoLog());
        LogAuditoria registro = sessionFactory.fromSession(sessao -> sessao.createQuery(
                "SELECT l FROM LogAuditoria l JOIN FETCH l.funcionario ORDER BY l.idLog DESC", LogAuditoria.class)
                .setMaxResults(1).getSingleResult());
        assertEquals("lucas", registro.getFuncionario().getLogin());
        assertEquals(AGORA, registro.getDataHora());
    }

    @Test
    void loginRepetidoViraRegraDeNegocioENaoGravaOLog() {
        Funcionario lucas = cadastrarLucas();
        Funcionario outro = funcionario("Outro Lucas", "33333333333", "lucas", Papel.OPERACIONAL);
        outro.setEmail("outro@saboremagia.com.br");

        assertThrows(RegraDeNegocioException.class,
                () -> dao.cadastrar(outro, new LogAuditoria(lucas, "Cadastrou", "funcionario", AGORA)));

        assertEquals(1, dao.listarTodos().size());
        assertEquals(1, linhasDoLog());
    }

    @Test
    void buscarPorLoginNaoDiferenciaMaiusculas() {
        cadastrarLucas();

        assertEquals("Lucas", dao.buscarPorLogin(" LUCAS ").getNome());
        assertNull(dao.buscarPorLogin("ninguem"));
        assertNull(dao.buscarPorLogin(null));
    }

    @Test
    void conferenciaDeCpfEEmailEmUso() {
        cadastrarLucas();

        assertTrue(dao.cpfEmUso("11111111111"));
        assertFalse(dao.cpfEmUso("99999999999"));
        assertTrue(dao.emailEmUso("LUCAS@saboremagia.com.br"));
        assertFalse(dao.emailEmUso("outro@saboremagia.com.br"));
    }

    @Test
    void contaPorPapel() {
        Funcionario lucas = cadastrarLucas();
        dao.cadastrar(funcionario("Leonor", "22222222222", "leonor", Papel.OPERACIONAL),
                new LogAuditoria(lucas, "Cadastrou", "funcionario", AGORA));

        assertEquals(1, dao.contarPorPapel(Papel.SUPER_ADMIN));
        assertEquals(1, dao.contarPorPapel(Papel.OPERACIONAL));
        assertEquals(0, dao.contarPorPapel(Papel.ADMINISTRATIVO));
    }

    @Test
    void atualizarTrocaOPapelEGravaOLog() {
        Funcionario lucas = cadastrarLucas();
        Funcionario leonor = funcionario("Leonor", "22222222222", "leonor", Papel.OPERACIONAL);
        dao.cadastrar(leonor, new LogAuditoria(lucas, "Cadastrou", "funcionario", AGORA));

        leonor.setPapel(Papel.ADMINISTRATIVO);
        dao.atualizar(leonor, new LogAuditoria(lucas, "Trocou o papel", "funcionario", AGORA));

        assertEquals(Papel.ADMINISTRATIVO, dao.buscarPorId(leonor.getIdFuncionario()).getPapel());
        assertEquals(3, linhasDoLog());
    }

    @Test
    void gravaDependentesETelefonesETrocaOsTelefonesNaEdicao() {
        Funcionario lucas = cadastrarLucas();
        Funcionario leonor = funcionario("Leonor", "22222222222", "leonor", Papel.OPERACIONAL);
        leonor.setDependentes(1);
        leonor.trocarTelefones(List.of("19981110003", "1938870001"));
        dao.cadastrar(leonor, new LogAuditoria(lucas, "Cadastrou", "funcionario", AGORA));

        Funcionario lida = dao.buscarPorId(leonor.getIdFuncionario());
        assertEquals(1, lida.getDependentes());
        assertEquals(List.of("19981110003", "1938870001"), lida.getTelefones());

        lida.setDependentes(null);
        lida.trocarTelefones(List.of("1938870001", "19999990000"));
        dao.atualizar(lida, new LogAuditoria(lucas, "Atualizou", "funcionario", AGORA));

        Funcionario relida = dao.buscarPorId(leonor.getIdFuncionario());
        assertNull(relida.getDependentes());
        assertEquals(List.of("1938870001", "19999990000"), relida.getTelefones());
        assertEquals(2L, (long) sessionFactory.fromSession(sessao -> sessao.createQuery(
                "SELECT COUNT(t) FROM TelefoneFuncionario t", Long.class).getSingleResult()));
    }

    @Test
    void atualizarFuncionarioQueNaoExisteLanca() {
        Funcionario lucas = cadastrarLucas();
        Funcionario fantasma = funcionario("Fantasma", "44444444444", "fantasma", Papel.OPERACIONAL);
        fantasma.setIdFuncionario(999);

        assertThrows(IllegalArgumentException.class,
                () -> dao.atualizar(fantasma, new LogAuditoria(lucas, "Trocou", "funcionario", AGORA)));
        assertEquals(1, linhasDoLog());
    }

    @Test
    void listaSetoresCargosEFuncionariosEmOrdemDeNome() {
        Funcionario lucas = cadastrarLucas();
        dao.cadastrar(funcionario("Ana", "22222222222", "ana", Papel.OPERACIONAL),
                new LogAuditoria(lucas, "Cadastrou", "funcionario", AGORA));

        assertEquals(List.of("Atendimento", "Produção"), dao.listarSetores().stream().map(Setor::getNome).toList());
        assertEquals(List.of("Atendente", "Confeiteira Chefe"), dao.listarCargos().stream().map(Cargo::getNome).toList());
        assertEquals(List.of("Ana", "Lucas"), dao.listarTodos().stream().map(Funcionario::getNome).toList());
        assertEquals("Atendimento", dao.buscarSetor(atendimento.getIdSetor()).getNome());
        assertNull(dao.buscarCargo(999));
    }
}

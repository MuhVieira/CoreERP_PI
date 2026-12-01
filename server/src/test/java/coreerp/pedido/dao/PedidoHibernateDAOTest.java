package coreerp.pedido.dao;

import coreerp.cliente.dao.ClienteHibernateDAO;
import coreerp.cliente.model.Cliente;
import coreerp.cliente.model.Endereco;
import coreerp.cliente.model.TelefoneCliente;
import coreerp.comum.RegraDeNegocioException;
import coreerp.pedido.FormaEntrega;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.TipoPedido;
import coreerp.pedido.enums.TipoPersonalizacao;
import coreerp.pedido.model.ItemPedido;
import coreerp.pedido.model.Pedido;
import coreerp.pedido.model.Personalizacao;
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

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes do {@link PedidoHibernateDAO} com banco H2 em memória: cada teste começa com um banco
 * novo, criado pelas entidades do pedido e do cliente.
 */
class PedidoHibernateDAOTest {

    private static final int ID_BOLO = 1;
    private static final int ID_BRIGADEIRO = 4;
    private static final LocalDateTime MANHA = LocalDateTime.of(2026, 11, 26, 9, 0);

    private SessionFactory sessionFactory;
    private PedidoDAO dao;
    private ClienteHibernateDAO clientes;
    private Cliente ana;

    @BeforeEach
    void prepararDados() {
        Configuration configuracao = new Configuration();
        configuracao.addAnnotatedClass(Cliente.class);
        configuracao.addAnnotatedClass(Endereco.class);
        configuracao.addAnnotatedClass(TelefoneCliente.class);
        configuracao.addAnnotatedClass(Pedido.class);
        configuracao.addAnnotatedClass(ItemPedido.class);
        configuracao.addAnnotatedClass(Setor.class);
        configuracao.addAnnotatedClass(Cargo.class);
        configuracao.addAnnotatedClass(Funcionario.class);
        configuracao.addAnnotatedClass(TelefoneFuncionario.class);
        configuracao.addAnnotatedClass(LogAuditoria.class);
        configuracao.setProperty("hibernate.connection.driver_class", "org.h2.Driver");
        configuracao.setProperty("hibernate.connection.url",
                "jdbc:h2:mem:pedido_teste_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
        configuracao.setProperty("hibernate.connection.username", "sa");
        configuracao.setProperty("hibernate.connection.password", "");
        configuracao.setProperty("hibernate.hbm2ddl.auto", "create-drop");
        sessionFactory = configuracao.buildSessionFactory();

        dao = new PedidoHibernateDAO(sessionFactory);
        clientes = new ClienteHibernateDAO(sessionFactory);
        ana = new Cliente("Ana Paula Ribeiro", "32165498791", LocalDate.of(1990, 4, 12));
        ana.adicionarEndereco(new Endereco("13330010", "Rua Pedro Gonçalves", "120", null,
                "Centro", "Indaiatuba", "SP"));
        clientes.salvar(ana);
    }

    @AfterEach
    void encerrar() {
        sessionFactory.close();
    }

    private Pedido encomendaParaEntregar(LocalDateTime quando) {
        Pedido pedido = new Pedido();
        pedido.setCliente(ana);
        pedido.setEndereco(ana.getEnderecos().get(0));
        pedido.setDataHoraPedido(quando);
        pedido.setTipoPedido(TipoPedido.ENCOMENDA);
        pedido.setFormaEntrega(FormaEntrega.ENTREGA);
        pedido.setObservacoes("Bolo de aniversário com a frase \"Parabéns Ana\"");
        pedido.adicionarItem(new ItemPedido(ID_BOLO, 1, new BigDecimal("89.90")));
        pedido.adicionarItem(new ItemPedido(ID_BRIGADEIRO, 12, new BigDecimal("8.50")));
        return pedido;
    }

    private Pedido balcao(LocalDateTime quando) {
        Pedido pedido = new Pedido();
        pedido.setCliente(ana);
        pedido.setDataHoraPedido(quando);
        pedido.setTipoPedido(TipoPedido.BALCAO);
        pedido.setFormaEntrega(FormaEntrega.RETIRADA);
        pedido.adicionarItem(new ItemPedido(ID_BRIGADEIRO, 6, new BigDecimal("8.50")));
        return pedido;
    }

    private Object colunaDoBanco(String sql, int idPedido) {
        return sessionFactory.fromSession(sessao -> sessao.createNativeQuery(sql, Object.class)
                .setParameter("id", idPedido)
                .getSingleResult());
    }

    private Funcionario gerenteGravado() {
        Setor administrativo = new Setor("Administrativo");
        Cargo gerente = new Cargo("Gerente Administrativo", new BigDecimal("4500.00"));
        Funcionario jose = new Funcionario("José Almeida", "22222222222", "jose@saboremagia.com.br",
                LocalDate.of(1985, 6, 2), LocalDate.of(2021, 3, 1), "jose", Papel.ADMINISTRATIVO);
        jose.setSetor(administrativo);
        jose.setCargo(gerente);
        jose.setSenhaHash("pbkdf2_sha256$1000$sal$hash");
        sessionFactory.inTransaction(sessao -> {
            sessao.persist(administrativo);
            sessao.persist(gerente);
            sessao.persist(jose);
        });
        return jose;
    }

    private long linhasDoLog() {
        return sessionFactory.fromSession(sessao ->
                sessao.createQuery("SELECT COUNT(l) FROM LogAuditoria l", Long.class).getSingleResult());
    }

    @Test
    void salvarDefineOIdEGravaOPedidoComOsItens() {
        Pedido pedido = encomendaParaEntregar(MANHA);

        dao.salvar(pedido);

        assertTrue(pedido.getIdPedido() > 0);
        Pedido lido = dao.buscarPorId(pedido.getIdPedido());
        assertEquals(ana.getIdCliente(), lido.getCliente().getIdCliente());
        assertEquals("Ana Paula Ribeiro", lido.getCliente().getNome());
        assertEquals(ana.getEnderecos().get(0).getIdEndereco(), lido.getEndereco().getIdEndereco());
        assertEquals(MANHA, lido.getDataHoraPedido());
        assertEquals(TipoPedido.ENCOMENDA, lido.getTipoPedido());
        assertEquals(FormaEntrega.ENTREGA, lido.getFormaEntrega());
        assertEquals(StatusPedido.AGUARDANDO_PAGAMENTO, lido.getStatusPedido());
        assertEquals("Bolo de aniversário com a frase \"Parabéns Ana\"", lido.getObservacoes());
        assertEquals(List.of(ID_BOLO, ID_BRIGADEIRO),
                lido.getItens().stream().map(ItemPedido::getIdProduto).toList());
        assertEquals(12, lido.getItens().get(1).getQuantidade());
        assertEquals(new BigDecimal("191.90"), lido.calcularTotal());
    }

    @Test
    void pedidoDeRetiradaFicaSemEnderecoEBalcaoViraProntaEntrega() {
        Pedido pedido = balcao(MANHA);

        dao.salvar(pedido);

        Pedido lido = dao.buscarPorId(pedido.getIdPedido());
        assertNull(lido.getEndereco());
        assertEquals(TipoPedido.BALCAO, lido.getTipoPedido());
        assertEquals("PRONTA_ENTREGA",
                colunaDoBanco("select tipo_pedido from pedido where id_pedido = :id", pedido.getIdPedido()));
    }

    @Test
    void personalizacaoVoltaComOPrecoDeVendaSomadoEAsLinhasDaTabelaPropria() {
        Pedido pedido = balcao(MANHA);
        ItemPedido bolo = new ItemPedido(ID_BOLO, 2, new BigDecimal("89.90"));
        bolo.anotar("sem lactose");
        bolo.adicionarPersonalizacao(new Personalizacao(5, "Ovos", TipoPersonalizacao.REMOVER,
                new BigDecimal("4.000"), BigDecimal.ZERO));
        bolo.adicionarPersonalizacao(new Personalizacao(20, "Granulado", TipoPersonalizacao.ADICIONAR,
                new BigDecimal("0.030"), new BigDecimal("3.00")));
        pedido.adicionarItem(bolo);

        dao.salvar(pedido);
        pedido.avancarPara(StatusPedido.EM_PRODUCAO);
        dao.atualizar(pedido);

        ItemPedido lido = dao.buscarPorId(pedido.getIdPedido()).getItens().get(0);
        assertEquals(new BigDecimal("92.90"), lido.getPrecoUnitario());
        assertEquals("sem lactose", lido.getObservacao());
        assertEquals(List.of(TipoPersonalizacao.ADICIONAR, TipoPersonalizacao.REMOVER),
                lido.getPersonalizacoes().stream().map(Personalizacao::getTipo).toList());
        assertEquals(List.of(20, 5), lido.getPersonalizacoes().stream().map(Personalizacao::getIdInsumo).toList());
        assertEquals(new BigDecimal("0.030"), lido.getPersonalizacoes().get(0).getQuantidade());
        assertEquals(new BigDecimal("3.00"), lido.getPersonalizacoes().get(0).getPrecoAdicional());
        assertEquals(new BigDecimal("185.80"), lido.calcularSubtotal());
        assertEquals(new BigDecimal("236.80"), dao.buscarPorId(pedido.getIdPedido()).calcularTotal());
    }

    @Test
    void atualizarGravaONovoStatus() {
        Pedido pedido = encomendaParaEntregar(MANHA);
        dao.salvar(pedido);

        pedido.avancarPara(StatusPedido.EM_PRODUCAO);
        dao.atualizar(pedido);

        Pedido lido = dao.buscarPorId(pedido.getIdPedido());
        assertEquals(StatusPedido.EM_PRODUCAO, lido.getStatusPedido());
        assertEquals(2, lido.getItens().size());
    }

    @Test
    void atualizarGravaOItemRemovidoEOAcrescentado() {
        Pedido pedido = encomendaParaEntregar(MANHA);
        dao.salvar(pedido);
        Pedido lido = dao.buscarPorId(pedido.getIdPedido());

        lido.removerItem(lido.getItens().get(1));
        lido.adicionarItem(new ItemPedido(ID_BRIGADEIRO, 20, new BigDecimal("8.50")));
        dao.atualizar(lido);

        Pedido relido = dao.buscarPorId(pedido.getIdPedido());
        assertEquals(2, relido.getItens().size());
        assertEquals(new BigDecimal("259.90"), relido.calcularTotal());
    }

    @Test
    void atualizarComLogGravaOStatusEOLogJuntos() {
        Funcionario jose = gerenteGravado();
        Pedido pedido = balcao(MANHA);
        dao.salvar(pedido);
        pedido.avancarPara(StatusPedido.EM_PRODUCAO);

        dao.atualizar(pedido, new LogAuditoria(jose, "Concluiu o pedido com saldo devedor", "pedido", MANHA));

        assertEquals(StatusPedido.EM_PRODUCAO, dao.buscarPorId(pedido.getIdPedido()).getStatusPedido());
        assertEquals(1L, linhasDoLog());
    }

    @Test
    void logComUsuarioQueNaoEstaNoBancoNaoGravaNemOPedido() {
        Pedido pedido = balcao(MANHA);
        dao.salvar(pedido);
        pedido.avancarPara(StatusPedido.EM_PRODUCAO);
        Funcionario fantasma = new Funcionario("Fantasma", "99999999999", "fantasma@saboremagia.com.br",
                LocalDate.of(1990, 1, 1), LocalDate.of(2024, 1, 1), "fantasma", Papel.ADMINISTRATIVO);
        fantasma.setIdFuncionario(999);

        assertThrows(RegraDeNegocioException.class,
                () -> dao.atualizar(pedido, new LogAuditoria(fantasma, "Exceção de saldo", "pedido", MANHA)));

        assertEquals(StatusPedido.AGUARDANDO_PAGAMENTO, dao.buscarPorId(pedido.getIdPedido()).getStatusPedido());
        assertEquals(0L, linhasDoLog());
    }

    @Test
    void atualizarPedidoQueNaoExisteDaErro() {
        Pedido pedido = encomendaParaEntregar(MANHA);
        pedido.setIdPedido(99);

        assertThrows(IllegalArgumentException.class, () -> dao.atualizar(pedido));
    }

    @Test
    void buscarPedidoQueNaoExisteDevolveNull() {
        assertNull(dao.buscarPorId(99));
    }

    @Test
    void listarPorStatusTrazSoOsDoStatusDoMaisAntigoParaOMaisNovo() {
        Pedido tarde = balcao(MANHA.plusHours(5));
        Pedido cedo = encomendaParaEntregar(MANHA);
        Pedido emProducao = balcao(MANHA.plusHours(1));
        dao.salvar(tarde);
        dao.salvar(cedo);
        emProducao.avancarPara(StatusPedido.EM_PRODUCAO);
        dao.salvar(emProducao);

        List<Pedido> aguardando = dao.listarPorStatus(StatusPedido.AGUARDANDO_PAGAMENTO);

        assertEquals(List.of(cedo.getIdPedido(), tarde.getIdPedido()),
                aguardando.stream().map(Pedido::getIdPedido).toList());
        assertEquals(1, aguardando.get(1).getItens().size());
    }

    @Test
    void deletarApagaOPedidoEOsItens() {
        Pedido pedido = encomendaParaEntregar(MANHA);
        dao.salvar(pedido);

        dao.deletar(pedido.getIdPedido());

        assertNull(dao.buscarPorId(pedido.getIdPedido()));
        assertEquals(0L, ((Number) colunaDoBanco("select count(*) from item_pedido where id_pedido = :id",
                pedido.getIdPedido())).longValue());
        dao.deletar(pedido.getIdPedido());
    }

    @Test
    void clienteComPedidoNaoPodeSerExcluido() {
        dao.salvar(encomendaParaEntregar(MANHA));

        assertThrows(RegraDeNegocioException.class, () -> clientes.deletar(ana.getIdCliente()));
        assertNotNull(clientes.buscarPorId(ana.getIdCliente()));
    }

    @Test
    void clienteQueNaoEstaNoBancoDaErroDeRegra() {
        Pedido pedido = balcao(MANHA);
        Cliente semCadastro = new Cliente("José Carlos Lima", "98765432100", LocalDate.of(1985, 1, 20));
        semCadastro.setIdCliente(99);
        pedido.setCliente(semCadastro);

        assertThrows(RegraDeNegocioException.class, () -> dao.salvar(pedido));
    }
}

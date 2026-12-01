package coreerp.insumo.remoto;

import coreerp.comum.RegraDeNegocioException;
import coreerp.fornecedor.model.Fornecedor;
import coreerp.fornecedor.model.TelefoneFornecedor;
import coreerp.insumo.InsumoDTO;
import coreerp.insumo.MovimentacaoDTO;
import coreerp.insumo.NovoInsumoDTO;
import coreerp.insumo.TipoDeAjuste;
import coreerp.insumo.model.Insumo;
import coreerp.insumo.model.MovimentacaoEstoque;
import coreerp.insumo.service.EstoqueInsumoServiceImpl;
import coreerp.pedido.model.ItemPedido;
import coreerp.pedido.model.Pedido;
import coreerp.produto.model.Adicional;
import coreerp.produto.model.ItemReceita;
import coreerp.produto.model.Produto;
import coreerp.usuario.Papel;
import coreerp.usuario.dao.FuncionarioDAO;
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
import java.util.ArrayList;
import java.util.List;
import coreerp.pedido.enums.TipoPersonalizacao;
import coreerp.pedido.model.Personalizacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * O estoque pela rede sobre um H2 com as tabelas do estoque, dos fornecedores e dos funcionários,
 * para conferir também o log de auditoria das movimentações manuais (RF18).
 */
class InsumoRemotoImplTest {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 30, 15, 0);
    private static final Clock RELOGIO = Clock.fixed(AGORA.atZone(FUSO).toInstant(), FUSO);

    private SessionFactory banco;
    private InsumoRemotoImpl remoto;
    private final List<Pedido> pedidos = new ArrayList<>();
    private final List<Produto> produtos = new ArrayList<>();
    private Funcionario jose;
    private Funcionario lucas;
    private Fornecedor granja;
    private Insumo ovos;

    @BeforeEach
    void preparar() {
        Configuration c = new Configuration();
        for (Class<?> classe : List.of(Setor.class, Cargo.class, Funcionario.class, TelefoneFuncionario.class,
                LogAuditoria.class, Insumo.class, MovimentacaoEstoque.class, Fornecedor.class, TelefoneFornecedor.class)) {
            c.addAnnotatedClass(classe);
        }
        c.setProperty("hibernate.connection.driver_class", "org.h2.Driver");
        c.setProperty("hibernate.connection.url", "jdbc:h2:mem:insumo_remoto_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
        c.setProperty("hibernate.connection.username", "sa");
        c.setProperty("hibernate.connection.password", "");
        c.setProperty("hibernate.hbm2ddl.auto", "create-drop");
        banco = c.buildSessionFactory();

        EntityManager em = banco.createEntityManager();
        em.getTransaction().begin();
        Setor setor = new Setor("Produção");
        Cargo cargo = new Cargo("Confeiteiro", new BigDecimal("2500.00"));
        em.persist(setor);
        em.persist(cargo);
        jose = new Funcionario("José", "52998224725", "jose@saboremagia.com.br", LocalDate.of(1990, 1, 1),
                LocalDate.of(2022, 1, 1), "jose", Papel.OPERACIONAL);
        jose.setSetor(setor);
        jose.setCargo(cargo);
        jose.setSenhaHash("x");
        em.persist(jose);
        lucas = new Funcionario("Lucas", "11144477735", "lucas@saboremagia.com.br", LocalDate.of(1990, 1, 1),
                LocalDate.of(2022, 1, 1), "lucas", Papel.ADMINISTRATIVO);
        lucas.setSetor(setor);
        lucas.setCargo(cargo);
        lucas.setSenhaHash("x");
        em.persist(lucas);
        granja = new Fornecedor("Granja Ovos do Sol", "66777888000181", null);
        em.persist(granja);
        ovos = new Insumo("Ovos", "un", new BigDecimal("30"), new BigDecimal("0.90"));
        ovos.setQuantidadeEstoque(new BigDecimal("40"));
        em.persist(ovos);
        em.getTransaction().commit();
        em.close();

        Produto bolo = new Produto(1, "Bolo", BigDecimal.TEN);
        bolo.adicionarItemReceita(new ItemReceita(ovos, new BigDecimal("6")));
        produtos.add(bolo);

        FuncionarioDAO funcionarios = new FuncionarioHibernateDAO(banco);
        remoto = new InsumoRemotoImpl(new EstoqueInsumoServiceImpl(banco, RELOGIO), () -> pedidos, () -> produtos,
                () -> List.of(granja), funcionarios::listarTodos, new ConferenciaDePapel(funcionarios), RELOGIO);
    }

    @AfterEach
    void fechar() {
        banco.close();
    }

    private void pedido(int id, int bolos, LocalDateTime entrega) {
        Pedido pedido = new Pedido();
        pedido.setIdPedido(id);
        pedido.setDataHoraEntrega(entrega);
        pedido.adicionarItem(new ItemPedido(1, bolos, BigDecimal.TEN));
        pedidos.add(pedido);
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

    @Test
    void consumoPrevistoPelosPedidosDosProximos7Dias() {
        pedido(1, 2, AGORA.plusDays(2));
        pedido(2, 3, AGORA.plusDays(5));
        pedido(3, 10, AGORA.plusDays(20));

        InsumoDTO dto = remoto.listarInsumos().getFirst();

        assertEquals(0, new BigDecimal("30").compareTo(dto.consumoPrevisto()));
        assertEquals(2, dto.pedidos());
        assertEquals(0, new BigDecimal("10").compareTo(dto.saldoPrevisto()));
        assertNull(dto.ultimoFornecedor());
    }

    @Test
    void entradaDeCompraSomaGuardaOFornecedorEVaiParaOLog() {
        InsumoDTO depois = remoto.registrarEntrada(jose.getIdFuncionario(), ovos.getIdInsumo(), granja.getIdFornecedor(),
                new BigDecimal("60"), new BigDecimal("0.85"));

        assertEquals(0, new BigDecimal("100").compareTo(depois.saldo()));
        assertEquals("Granja Ovos do Sol", depois.ultimoFornecedor());
        assertEquals(List.of("Entrada de compra de 60 un de Ovos (Granja Ovos do Sol, R$ 0,85 por un)"), log());
        MovimentacaoDTO m = remoto.listarMovimentacoes(7).getFirst();
        assertEquals("ENTRADA_COMPRA", m.tipo());
        assertEquals("Granja Ovos do Sol", m.fornecedor());
        assertEquals("José", m.quemRegistrou());
    }

    @Test
    void perdaEAjusteTiramDoEstoqueComOMotivoNoLog() {
        remoto.registrarAjuste(jose.getIdFuncionario(), ovos.getIdInsumo(), TipoDeAjuste.PERDA, new BigDecimal("4"),
                "caíram da bancada");
        InsumoDTO depois = remoto.registrarAjuste(jose.getIdFuncionario(), ovos.getIdInsumo(), TipoDeAjuste.PARA_MAIS,
                new BigDecimal("2"), "contagem física");

        assertEquals(0, new BigDecimal("38").compareTo(depois.saldo()));
        assertEquals(List.of("Perda de 4 un de Ovos (caíram da bancada)",
                "Ajuste de estoque de Ovos: +2 un (contagem física)"), log());
        assertEquals(List.of("AJUSTE_ENTRADA", "PERDA"),
                remoto.listarMovimentacoes(1).stream().map(MovimentacaoDTO::tipo).toList());
    }

    @Test
    void ajusteSemMotivoOuDeUsuarioDesconhecidoERecusadoSemMexerNoEstoque() {
        assertEquals("Informe o motivo: todo ajuste de estoque fica registrado com ele.",
                assertThrows(RegraDeNegocioException.class, () -> remoto.registrarAjuste(jose.getIdFuncionario(),
                        ovos.getIdInsumo(), TipoDeAjuste.PERDA, BigDecimal.ONE, " ")).getMessage());
        assertEquals("O seu usuário não foi encontrado no servidor. Entre de novo no sistema.",
                assertThrows(RegraDeNegocioException.class, () -> remoto.registrarAjuste(999,
                        ovos.getIdInsumo(), TipoDeAjuste.PERDA, BigDecimal.ONE, "estragou")).getMessage());
        assertEquals("Insumo com ID 77 não foi encontrado.",
                assertThrows(RegraDeNegocioException.class, () -> remoto.registrarAjuste(jose.getIdFuncionario(),
                        77, TipoDeAjuste.PERDA, BigDecimal.ONE, "estragou")).getMessage());
        assertEquals(0, new BigDecimal("40").compareTo(remoto.listarInsumos().getFirst().saldo()));
        assertEquals(List.of(), log());
    }

    @Test
    void cadastroDeVariosInsumosEntraTudoJuntoComOLog() {
        EstoqueInsumoServiceImpl estoque = new EstoqueInsumoServiceImpl(banco, RELOGIO);
        Insumo glucose = new Insumo("Glucose de milho", "g", new BigDecimal("500"), new BigDecimal("0.03"));
        Insumo corante = new Insumo("Corante vermelho", "ml", new BigDecimal("50"), new BigDecimal("0.12"));

        estoque.cadastrarInsumos(List.of(glucose, corante), jose.getIdFuncionario());

        assertEquals(3, remoto.listarInsumos().size());
        assertEquals(List.of("Importou 2 insumos por CSV: Glucose de milho, Corante vermelho"), log());
    }

    @Test
    void cadastroDeVariosInsumosComUmInvalidoNaoGravaNenhum() {
        EstoqueInsumoServiceImpl estoque = new EstoqueInsumoServiceImpl(banco, RELOGIO);
        Insumo glucose = new Insumo("Glucose de milho", "g", new BigDecimal("500"), new BigDecimal("0.03"));
        Insumo semUnidade = new Insumo("Corante", " ", BigDecimal.ZERO, BigDecimal.ONE);

        assertThrows(IllegalArgumentException.class,
                () -> estoque.cadastrarInsumos(List.of(glucose, semUnidade), jose.getIdFuncionario()));
        assertEquals(1, remoto.listarInsumos().size());
    }

    @Test
    void historicoAceitaDe1A365Dias() {
        assertThrows(RegraDeNegocioException.class, () -> remoto.listarMovimentacoes(0));
        assertThrows(RegraDeNegocioException.class, () -> remoto.listarMovimentacoes(366));
    }

    @Test
    void gestaoCadastraInsumoComSaldoZeradoEOLogRegistra() {
        InsumoDTO novo = remoto.cadastrarInsumo(lucas.getIdFuncionario(), new NovoInsumoDTO(" Leite condensado ", "g",
                new BigDecimal("1200"), new BigDecimal("0.0185"), LocalDate.of(2027, 3, 1)));

        assertEquals("Leite condensado", novo.nome());
        assertEquals(0, novo.saldo().signum());
        assertEquals(0, new BigDecimal("1200").compareTo(novo.estoqueMinimo()));
        assertEquals(LocalDate.of(2027, 3, 1), novo.validade());
        assertEquals(List.of("Cadastrou o insumo Leite condensado (g) com estoque mínimo 1200 e custo 0,0185 por g"),
                log());
    }

    @Test
    void insumoRepetidoOuDeQuemNaoEhGestaoNaoEntra() {
        NovoInsumoDTO repetido = new NovoInsumoDTO("ovos", "un", BigDecimal.ZERO, BigDecimal.ONE, null);
        assertEquals("Já existe um insumo com o nome \"ovos\".", assertThrows(RegraDeNegocioException.class,
                () -> remoto.cadastrarInsumo(lucas.getIdFuncionario(), repetido)).getMessage());
        assertEquals("Só um usuário Administrativo pode cadastrar insumos.", assertThrows(RegraDeNegocioException.class,
                () -> remoto.cadastrarInsumo(jose.getIdFuncionario(), new NovoInsumoDTO("Açúcar", "g", BigDecimal.ZERO,
                        BigDecimal.ONE, null))).getMessage());
        assertEquals("A unidade de medida é obrigatória.", assertThrows(RegraDeNegocioException.class,
                () -> remoto.cadastrarInsumo(lucas.getIdFuncionario(), new NovoInsumoDTO("Açúcar", " ", BigDecimal.ZERO,
                        BigDecimal.ONE, null))).getMessage());
        assertEquals(1, remoto.listarInsumos().size());
        assertEquals(List.of(), log());
    }

    @Test
    void alterarOCadastroNaoMexeNoSaldoEVaiParaOLog() {
        InsumoDTO alterado = remoto.atualizarInsumo(lucas.getIdFuncionario(), ovos.getIdInsumo(),
                new NovoInsumoDTO("Ovos brancos", "un", new BigDecimal("48"), new BigDecimal("0.95"), null));

        assertEquals("Ovos brancos", alterado.nome());
        assertEquals(0, new BigDecimal("40").compareTo(alterado.saldo()));
        assertEquals(0, new BigDecimal("48").compareTo(alterado.estoqueMinimo()));
        assertEquals(List.of("Alterou o cadastro do insumo Ovos (agora Ovos brancos): unidade un, estoque mínimo 48, "
                + "custo 0,95"), log());
        assertEquals("Insumo com ID 99 não foi encontrado.", assertThrows(RegraDeNegocioException.class,
                () -> remoto.atualizarInsumo(lucas.getIdFuncionario(), 99, new NovoInsumoDTO("X", "g", BigDecimal.ZERO,
                        BigDecimal.ONE, null))).getMessage());
    }

    @Test
    void gestaoExcluiOInsumoSemFichaESemMovimentacaoEOLogRegistra() {
        InsumoDTO corante = remoto.cadastrarInsumo(lucas.getIdFuncionario(), new NovoInsumoDTO("Corante azul", "ml",
                BigDecimal.ZERO, new BigDecimal("0.05"), null));

        remoto.excluirInsumo(lucas.getIdFuncionario(), corante.idInsumo());

        assertEquals(List.of("Ovos"), remoto.listarInsumos().stream().map(InsumoDTO::nome).toList());
        assertEquals("Excluiu o insumo Corante azul (sem movimentações)", log().getLast());
    }

    @Test
    void insumoNoCardapioDeAdicionaisNaoSai() {
        InsumoDTO granulado = remoto.cadastrarInsumo(lucas.getIdFuncionario(), new NovoInsumoDTO("Granulado", "g",
                BigDecimal.ZERO, new BigDecimal("0.03"), null));
        Insumo doCardapio = new Insumo("Granulado", "g", BigDecimal.ZERO, new BigDecimal("0.03"));
        doCardapio.setIdInsumo(granulado.idInsumo());
        List<Adicional> cardapio = new ArrayList<>(List.of(new Adicional(doCardapio, new BigDecimal("20"), BigDecimal.ONE)));
        FuncionarioDAO funcionarios = new FuncionarioHibernateDAO(banco);
        InsumoRemotoImpl comCardapio = new InsumoRemotoImpl(new EstoqueInsumoServiceImpl(banco, RELOGIO),
                () -> pedidos, () -> produtos, () -> List.of(granja), funcionarios::listarTodos,
                new ConferenciaDePapel(funcionarios), RELOGIO, () -> cardapio);

        assertEquals("Granulado está no cardápio de adicionais e não pode ser excluído: tire-o de lá antes "
                + "(Configurações › Adicionais).", assertThrows(RegraDeNegocioException.class,
                () -> comCardapio.excluirInsumo(lucas.getIdFuncionario(), granulado.idInsumo())).getMessage());

        cardapio.clear();
        comCardapio.excluirInsumo(lucas.getIdFuncionario(), granulado.idInsumo());
        assertEquals(List.of("Ovos"), remoto.listarInsumos().stream().map(InsumoDTO::nome).toList());
    }

    @Test
    void insumoDaPersonalizacaoDeUmPedidoNaoSai() {
        InsumoDTO granulado = remoto.cadastrarInsumo(lucas.getIdFuncionario(), new NovoInsumoDTO("Granulado", "g",
                BigDecimal.ZERO, new BigDecimal("0.03"), null));
        pedido(7, 1, LocalDateTime.of(2026, 12, 2, 10, 0));
        pedidos.getLast().getItens().getFirst().adicionarPersonalizacao(new Personalizacao(granulado.idInsumo(),
                "Granulado", TipoPersonalizacao.ADICIONAR, new BigDecimal("20"), BigDecimal.ONE));

        assertEquals("Granulado foi acrescentado ou tirado em 1 pedido e não pode ser excluído: o pedido guarda a "
                + "personalização (RN07).", assertThrows(RegraDeNegocioException.class,
                () -> remoto.excluirInsumo(lucas.getIdFuncionario(), granulado.idInsumo())).getMessage());
    }

    @Test
    void insumoNaFichaOuComMovimentacaoNaoSaiEOperacionalNaoExclui() {
        InsumoDTO corante = remoto.cadastrarInsumo(lucas.getIdFuncionario(), new NovoInsumoDTO("Corante azul", "ml",
                BigDecimal.ZERO, new BigDecimal("0.05"), null));
        remoto.registrarEntrada(lucas.getIdFuncionario(), corante.idInsumo(), granja.getIdFornecedor(),
                new BigDecimal("500"), new BigDecimal("0.05"));
        int antes = log().size();

        assertEquals("Ovos está na ficha técnica de Bolo e não pode ser excluído: tire-o dessa ficha antes "
                + "(Produtos › Ver ficha › Alterar produto).", assertThrows(RegraDeNegocioException.class,
                () -> remoto.excluirInsumo(lucas.getIdFuncionario(), ovos.getIdInsumo())).getMessage());
        assertEquals("Corante azul tem 1 movimentação no estoque e não pode ser excluído: o histórico do estoque "
                + "aponta para ele.", assertThrows(RegraDeNegocioException.class,
                () -> remoto.excluirInsumo(lucas.getIdFuncionario(), corante.idInsumo())).getMessage());
        assertEquals("Só um usuário Administrativo pode excluir insumos.", assertThrows(RegraDeNegocioException.class,
                () -> remoto.excluirInsumo(jose.getIdFuncionario(), corante.idInsumo())).getMessage());
        assertEquals("O insumo #99 não foi encontrado.", assertThrows(RegraDeNegocioException.class,
                () -> remoto.excluirInsumo(lucas.getIdFuncionario(), 99)).getMessage());
        assertEquals(2, remoto.listarInsumos().size());
        assertEquals(antes, log().size());
    }
}

package coreerp.insumo.service;

import coreerp.insumo.enums.MotivoMovimentacao;
import coreerp.insumo.enums.TipoMovimentacao;
import coreerp.insumo.model.Insumo;
import coreerp.insumo.model.MovimentacaoEstoque;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes do serviço de estoque de insumos com banco H2 em memória.
 *
 * Os primeiros testes reproduzem o contrato combinado com o Jefferson
 * (EstoqueInsumoEmMemoriaTest). Os demais cobrem a parte de insumos:
 * cadastro, entradas de compra, ajustes e perdas.
 *
 * O H2 cria as tabelas pelas entidades, sem as chaves estrangeiras do
 * PostgreSQL (fornecedor, pedido e funcionário). Por isso os números de
 * pedido, fornecedor e funcionário usados aqui não precisam existir.
 */
class EstoqueInsumoServiceTest {

    private SessionFactory sessionFactory;
    private EstoqueInsumoService estoque;
    private int idFarinha;
    private int idOvo;

    @BeforeEach
    void prepararDados() {
        Configuration configuracao = new Configuration();
        configuracao.addAnnotatedClass(Insumo.class);
        configuracao.addAnnotatedClass(MovimentacaoEstoque.class);
        configuracao.setProperty("hibernate.connection.driver_class", "org.h2.Driver");
        configuracao.setProperty("hibernate.connection.url",
                "jdbc:h2:mem:estoque_teste_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
        configuracao.setProperty("hibernate.connection.username", "sa");
        configuracao.setProperty("hibernate.connection.password", "");
        configuracao.setProperty("hibernate.hbm2ddl.auto", "create-drop");
        sessionFactory = configuracao.buildSessionFactory();

        estoque = new EstoqueInsumoServiceImpl(sessionFactory);
        idFarinha = novoInsumo("Farinha de trigo", "g", "1000", "200", "0.0065").getIdInsumo();
        idOvo = novoInsumo("Ovo", "un", "2", "6", "0.80").getIdInsumo();
    }

    @AfterEach
    void encerrar() {
        sessionFactory.close();
    }

    private Insumo novoInsumo(String nome, String unidade, String estoqueInicial,
                              String estoqueMinimo, String custo) {
        Insumo insumo = new Insumo(nome, unidade, new BigDecimal(estoqueMinimo), new BigDecimal(custo));
        insumo.setQuantidadeEstoque(new BigDecimal(estoqueInicial));
        return estoque.cadastrarInsumo(insumo);
    }

    private static void assertValor(String esperado, BigDecimal obtido) {
        assertEquals(0, new BigDecimal(esperado).compareTo(obtido),
                "esperado " + esperado + ", obtido " + obtido);
    }

    private BigDecimal estoqueDe(int idInsumo) {
        return estoque.buscarInsumo(idInsumo).getQuantidadeEstoque();
    }

    // ------------------------------------------------------------------
    // Contrato do Jefferson
    // ------------------------------------------------------------------

    @Test
    void buscarInsumoDevolveOInsumoOuNull() {
        assertEquals("Ovo", estoque.buscarInsumo(idOvo).getNome());
        assertNull(estoque.buscarInsumo(99999));
    }

    @Test
    void registrarSaidaDescontaDoEstoque() {
        estoque.registrarSaida(idFarinha, new BigDecimal("300"), MotivoMovimentacao.PRODUCAO, 10);

        assertValor("700", estoqueDe(idFarinha));
    }

    @Test
    void registrarSaidaGuardaAMovimentacao() {
        estoque.registrarSaida(idFarinha, new BigDecimal("300"), MotivoMovimentacao.PRODUCAO, 10);

        List<MovimentacaoEstoque> saidas = estoque.listarSaidasDoPedido(10);
        assertEquals(1, saidas.size());
        assertEquals(idFarinha, saidas.get(0).getIdInsumo());
        assertValor("300", saidas.get(0).getQuantidade());
        assertEquals(MotivoMovimentacao.PRODUCAO, saidas.get(0).getMotivoMovimentacao());
        assertEquals(TipoMovimentacao.SAIDA_PRODUCAO, saidas.get(0).getTipo());
        assertNotNull(saidas.get(0).getDataHora());
    }

    @Test
    void saidaMaiorQueOEstoqueDeixaNegativoSemBloquear() {
        estoque.registrarSaida(idOvo, new BigDecimal("3"), MotivoMovimentacao.PRODUCAO, 10);

        assertValor("-1", estoqueDe(idOvo));
    }

    @Test
    void listarSaidasTrazSoAsDoPedido() {
        estoque.registrarSaida(idFarinha, new BigDecimal("300"), MotivoMovimentacao.PRODUCAO, 10);
        estoque.registrarSaida(idOvo, new BigDecimal("1"), MotivoMovimentacao.PRODUCAO, 10);
        estoque.registrarSaida(idFarinha, new BigDecimal("100"), MotivoMovimentacao.PRODUCAO, 11);

        assertEquals(2, estoque.listarSaidasDoPedido(10).size());
        assertEquals(1, estoque.listarSaidasDoPedido(11).size());
        assertTrue(estoque.listarSaidasDoPedido(12).isEmpty());
    }

    @Test
    void saidaDeInsumoInexistenteDaErro() {
        assertThrows(IllegalArgumentException.class,
                () -> estoque.registrarSaida(99999, BigDecimal.ONE, MotivoMovimentacao.PRODUCAO, 10));
        assertTrue(estoque.listarSaidasDoPedido(10).isEmpty());
    }

    @Test
    void saidaComQuantidadeZeroOuNegativaDaErroESemMexerNoEstoque() {
        assertThrows(IllegalArgumentException.class,
                () -> estoque.registrarSaida(idFarinha, BigDecimal.ZERO, MotivoMovimentacao.PRODUCAO, 10));
        assertThrows(IllegalArgumentException.class,
                () -> estoque.registrarSaida(idFarinha, new BigDecimal("-5"), MotivoMovimentacao.PRODUCAO, 10));

        assertValor("1000", estoqueDe(idFarinha));
        assertTrue(estoque.listarSaidasDoPedido(10).isEmpty());
    }

    @Test
    void saidaSemMotivoDaErro() {
        assertThrows(IllegalArgumentException.class,
                () -> estoque.registrarSaida(idFarinha, BigDecimal.ONE, null, 10));
    }

    @Test
    void reclassificarComoPerdaTrocaOMotivoSemMexerNoEstoque() {
        estoque.registrarSaida(idFarinha, new BigDecimal("300"), MotivoMovimentacao.PRODUCAO, 10);
        estoque.registrarSaida(idFarinha, new BigDecimal("100"), MotivoMovimentacao.PRODUCAO, 11);

        estoque.reclassificarComoPerda(10);

        assertEquals(MotivoMovimentacao.PERDA, estoque.listarSaidasDoPedido(10).get(0).getMotivoMovimentacao());
        assertEquals(MotivoMovimentacao.PRODUCAO, estoque.listarSaidasDoPedido(11).get(0).getMotivoMovimentacao());
        assertValor("600", estoqueDe(idFarinha));
    }

    // ------------------------------------------------------------------
    // Cadastro de insumos
    // ------------------------------------------------------------------

    @Test
    void cadastrarInsumoGravaOsDadosComAsCasasCertas() {
        Insumo novo = estoque.cadastrarInsumo(new Insumo("  Açúcar  ", "g", new BigDecimal("100"), new BigDecimal("0.00456")));

        Insumo lido = estoque.buscarInsumo(novo.getIdInsumo());
        assertEquals("Açúcar", lido.getNome());
        assertValor("0.0046", lido.getCustoUnitario());
        assertValor("0", lido.getQuantidadeEstoque());
    }

    @Test
    void cadastrarInsumoComDadosInvalidosDaErro() {
        assertThrows(IllegalArgumentException.class,
                () -> estoque.cadastrarInsumo(new Insumo("  ", "g", BigDecimal.ZERO, BigDecimal.ONE)));
        assertThrows(IllegalArgumentException.class,
                () -> estoque.cadastrarInsumo(new Insumo("Sal", "", BigDecimal.ZERO, BigDecimal.ONE)));
        assertThrows(IllegalArgumentException.class,
                () -> estoque.cadastrarInsumo(new Insumo("Sal", "g", BigDecimal.ZERO, new BigDecimal("-1"))));
        assertThrows(IllegalArgumentException.class,
                () -> estoque.cadastrarInsumo(new Insumo("Sal", "g", new BigDecimal("-1"), BigDecimal.ONE)));
    }

    @Test
    void atualizarInsumoNaoAlteraAQuantidadeEmEstoque() {
        Insumo farinha = estoque.buscarInsumo(idFarinha);
        farinha.setNome("Farinha especial");
        farinha.setCustoUnitario(new BigDecimal("0.0100"));
        farinha.setQuantidadeEstoque(new BigDecimal("1"));

        estoque.atualizarInsumo(farinha);

        Insumo lido = estoque.buscarInsumo(idFarinha);
        assertEquals("Farinha especial", lido.getNome());
        assertValor("0.01", lido.getCustoUnitario());
        assertValor("1000", lido.getQuantidadeEstoque());
    }

    @Test
    void buscarPorNomeIgnoraMaiusculasEMinusculas() {
        assertEquals(1, estoque.buscarInsumosPorNome("TRIGO").size());
        assertEquals(idFarinha, estoque.buscarInsumosPorNome("trigo").get(0).getIdInsumo());
        assertTrue(estoque.buscarInsumosPorNome("xyz").isEmpty());
    }

    @Test
    void listarAbaixoDoMinimoTrazSoOsInsumosEmFalta() {
        List<Insumo> emFalta = estoque.listarInsumosAbaixoDoMinimo();
        assertEquals(1, emFalta.size());
        assertEquals(idOvo, emFalta.get(0).getIdInsumo());

        estoque.registrarEntrada(idOvo, 1, new BigDecimal("10"), new BigDecimal("0.80"), null);

        assertTrue(estoque.listarInsumosAbaixoDoMinimo().isEmpty());
    }

    // ------------------------------------------------------------------
    // Movimentações manuais
    // ------------------------------------------------------------------

    @Test
    void entradaDeCompraSomaEGravaFornecedorECusto() {
        estoque.registrarEntrada(idFarinha, 7, new BigDecimal("500"), new BigDecimal("0.007"), 3);

        assertValor("1500", estoqueDe(idFarinha));
        MovimentacaoEstoque entrada = estoque.listarMovimentacoes(idFarinha).get(0);
        assertEquals(TipoMovimentacao.ENTRADA_COMPRA, entrada.getTipo());
        assertEquals(Integer.valueOf(7), entrada.getIdFornecedor());
        assertEquals(Integer.valueOf(3), entrada.getIdFuncionario());
        assertValor("0.007", entrada.getCustoUnitario());
        // decisão pendente: a compra não muda o custo cadastrado do insumo
        assertValor("0.0065", estoque.buscarInsumo(idFarinha).getCustoUnitario());
    }

    @Test
    void entradaComCustoNegativoOuQuantidadeInvalidaDaErro() {
        assertThrows(IllegalArgumentException.class,
                () -> estoque.registrarEntrada(idFarinha, 7, BigDecimal.TEN, new BigDecimal("-1"), null));
        assertThrows(IllegalArgumentException.class,
                () -> estoque.registrarEntrada(idFarinha, 7, BigDecimal.ZERO, BigDecimal.ONE, null));
        assertThrows(IllegalArgumentException.class,
                () -> estoque.registrarEntrada(99999, 7, BigDecimal.TEN, BigDecimal.ONE, null));

        assertValor("1000", estoqueDe(idFarinha));
    }

    @Test
    void ajusteSomaOuSubtraiConformeOTipo() {
        estoque.registrarAjuste(idFarinha, TipoMovimentacao.AJUSTE_ENTRADA, new BigDecimal("50"), 3, "Contagem do inventário");
        assertValor("1050", estoqueDe(idFarinha));

        estoque.registrarAjuste(idFarinha, TipoMovimentacao.AJUSTE_SAIDA, new BigDecimal("150"), 3, "Contagem do inventário");
        assertValor("900", estoqueDe(idFarinha));

        assertEquals(2, estoque.listarMovimentacoes(idFarinha).size());
    }

    @Test
    void ajusteExigeTipoValidoFuncionarioEMotivo() {
        assertThrows(IllegalArgumentException.class,
                () -> estoque.registrarAjuste(idFarinha, TipoMovimentacao.PERDA, BigDecimal.TEN, 3, "x"));
        assertThrows(IllegalArgumentException.class,
                () -> estoque.registrarAjuste(idFarinha, TipoMovimentacao.AJUSTE_ENTRADA, BigDecimal.TEN, null, "x"));
        assertThrows(IllegalArgumentException.class,
                () -> estoque.registrarAjuste(idFarinha, TipoMovimentacao.AJUSTE_ENTRADA, BigDecimal.TEN, 3, "   "));

        assertValor("1000", estoqueDe(idFarinha));
    }

    @Test
    void perdaSubtraiEGravaOMotivo() {
        estoque.registrarPerda(idFarinha, new BigDecimal("30"), 3, "Caiu no chão");

        assertValor("970", estoqueDe(idFarinha));
        MovimentacaoEstoque perda = estoque.listarMovimentacoes(idFarinha).get(0);
        assertEquals(TipoMovimentacao.PERDA, perda.getTipo());
        assertEquals("Caiu no chão", perda.getMotivo());
        assertNull(perda.getIdPedido());
    }

    @Test
    void quantidadeQueArredondaParaZeroDaErro() {
        assertThrows(IllegalArgumentException.class,
                () -> estoque.registrarPerda(idFarinha, new BigDecimal("0.0004"), 3, "x"));
    }

    @Test
    void historicoVemDaMaisRecenteParaAMaisAntiga() {
        estoque.registrarPerda(idFarinha, BigDecimal.ONE, 3, "primeira");
        estoque.registrarPerda(idFarinha, BigDecimal.ONE, 3, "segunda");

        List<MovimentacaoEstoque> historico = estoque.listarMovimentacoes(idFarinha);
        assertEquals("segunda", historico.get(0).getMotivo());
        assertEquals("primeira", historico.get(1).getMotivo());
    }
}

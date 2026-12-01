package coreerp.producao.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.insumo.enums.MotivoMovimentacao;
import coreerp.insumo.model.Insumo;
import coreerp.insumo.model.MovimentacaoEstoque;
import coreerp.insumo.service.EstoqueInsumoService;
import coreerp.insumo.service.EstoqueInsumoServiceImpl;
import coreerp.producao.model.FaltaInsumo;
import coreerp.producao.model.ItemProducao;
import coreerp.produto.model.ItemReceita;
import coreerp.produto.model.Produto;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes da baixa de estoque usando o serviço de estoque de insumos de verdade,
 * com banco H2 em memória (mesma configuração do EstoqueInsumoServiceTest).
 */
class BaixaEstoqueServiceTest {

    private SessionFactory sessionFactory;
    private EstoqueInsumoService estoque;
    private BaixaEstoqueService service;
    private Insumo farinha;
    private Insumo ovo;
    private Insumo chocolate;
    private Produto bolo;
    private Produto brigadeiro;
    private Produto torta;

    @BeforeEach
    void prepararDados() {
        Configuration configuracao = new Configuration();
        configuracao.addAnnotatedClass(Insumo.class);
        configuracao.addAnnotatedClass(MovimentacaoEstoque.class);
        configuracao.setProperty("hibernate.connection.driver_class", "org.h2.Driver");
        configuracao.setProperty("hibernate.connection.url",
                "jdbc:h2:mem:baixa_teste_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
        configuracao.setProperty("hibernate.connection.username", "sa");
        configuracao.setProperty("hibernate.connection.password", "");
        configuracao.setProperty("hibernate.hbm2ddl.auto", "create-drop");
        sessionFactory = configuracao.buildSessionFactory();

        estoque = new EstoqueInsumoServiceImpl(sessionFactory);
        service = new BaixaEstoqueService(estoque);

        farinha = novoInsumo("Farinha de trigo", "g", "1000", "0.0065");
        ovo = novoInsumo("Ovo", "un", "5", "0.80");
        chocolate = novoInsumo("Chocolate em pó", "g", "500", "0.04");

        bolo = new Produto(1, "Bolo simples", new BigDecimal("60.00"));
        bolo.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("300")));
        bolo.adicionarItemReceita(new ItemReceita(ovo, new BigDecimal("3")));

        brigadeiro = new Produto(2, "Brigadeiro", new BigDecimal("2.50"));
        brigadeiro.adicionarItemReceita(new ItemReceita(chocolate, new BigDecimal("10")));

        torta = new Produto(3, "Torta de limão", new BigDecimal("80.00"));
        torta.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("200")));
        torta.adicionarItemReceita(new ItemReceita(ovo, new BigDecimal("2")));
    }

    @AfterEach
    void encerrar() {
        sessionFactory.close();
    }

    private Insumo novoInsumo(String nome, String unidade, String estoqueInicial, String custo) {
        Insumo insumo = new Insumo(nome, unidade, BigDecimal.ZERO, new BigDecimal(custo));
        insumo.setQuantidadeEstoque(new BigDecimal(estoqueInicial));
        return estoque.cadastrarInsumo(insumo);
    }

    private BigDecimal estoqueDe(Insumo insumo) {
        return estoque.buscarInsumo(insumo.getIdInsumo()).getQuantidadeEstoque();
    }

    private List<ItemProducao> pedidoGrande() {
        return List.of(new ItemProducao(bolo, 2), new ItemProducao(brigadeiro, 20), new ItemProducao(torta, 1));
    }

    private static void assertValor(String esperado, BigDecimal obtido) {
        assertEquals(0, new BigDecimal(esperado).compareTo(obtido),
                "esperado " + esperado + ", obtido " + obtido);
    }

    @Test
    void calcularConsumoMultiplicaPelaQuantidadeESomaInsumosRepetidos() {
        Map<Integer, BigDecimal> consumo = service.calcularConsumo(pedidoGrande());

        assertValor("800", consumo.get(farinha.getIdInsumo()));
        assertValor("8", consumo.get(ovo.getIdInsumo()));
        assertValor("200", consumo.get(chocolate.getIdInsumo()));
    }

    @Test
    void personalizacaoSomaOAcrescentadoETiraDaContaOIngredienteRemovido() {
        Map<Integer, BigDecimal> consumo = service.calcularConsumo(List.of(new ItemProducao(bolo, 2,
                Map.of(chocolate.getIdInsumo(), new BigDecimal("30"), ovo.getIdInsumo(), new BigDecimal("-3")))));

        assertFalse(consumo.containsKey(ovo.getIdInsumo()));
        assertValor("60", consumo.get(chocolate.getIdInsumo()));
        assertValor("600", consumo.get(farinha.getIdInsumo()));
    }

    @Test
    void estoqueSuficienteNaoTemFaltas() {
        assertTrue(service.verificarFaltas(List.of(new ItemProducao(bolo, 1))).isEmpty());
    }

    @Test
    void verificarFaltasApontaOQueFaltaSemMexerNoEstoque() {
        List<FaltaInsumo> faltas = service.verificarFaltas(pedidoGrande());

        assertEquals(1, faltas.size());
        assertEquals("Ovo", faltas.get(0).nomeInsumo());
        assertValor("8", faltas.get(0).necessario());
        assertValor("5", faltas.get(0).disponivel());
        assertValor("3", faltas.get(0).faltante());
        assertValor("5", estoqueDe(ovo));
    }

    @Test
    void baixarEstoqueDescontaCadaInsumoMesmoFicandoNegativo() {
        service.baixarEstoque(10, pedidoGrande());

        assertValor("200", estoqueDe(farinha));
        assertValor("-3", estoqueDe(ovo));
        assertValor("300", estoqueDe(chocolate));
        assertEquals(3, estoque.listarSaidasDoPedido(10).size());
    }

    @Test
    void baixarOMesmoPedidoDuasVezesDaErro() {
        service.baixarEstoque(10, pedidoGrande());

        assertThrows(RegraDeNegocioException.class, () -> service.baixarEstoque(10, pedidoGrande()));
        assertValor("200", estoqueDe(farinha));
    }

    @Test
    void insumoInexistenteNaoBaixaNada() {
        Insumo fantasma = new Insumo("Insumo fora do estoque", "g", BigDecimal.ZERO, BigDecimal.ONE);
        fantasma.setIdInsumo(9999);
        Produto estranho = new Produto(4, "Produto estranho", new BigDecimal("10.00"));
        estranho.adicionarItemReceita(new ItemReceita(fantasma, BigDecimal.ONE));

        assertThrows(RegraDeNegocioException.class,
                () -> service.baixarEstoque(10, List.of(new ItemProducao(bolo, 1), new ItemProducao(estranho, 1))));
        assertValor("1000", estoqueDe(farinha));
        assertTrue(estoque.listarSaidasDoPedido(10).isEmpty());
    }

    @Test
    void quantidadeMenorQueUmDaErro() {
        assertThrows(RegraDeNegocioException.class,
                () -> service.calcularConsumo(List.of(new ItemProducao(bolo, 0))));
    }

    @Test
    void produtoSemFichaTecnicaNaoConsomeNada() {
        Produto refrigerante = new Produto(5, "Refrigerante", new BigDecimal("6.00"));

        assertTrue(service.calcularConsumo(List.of(new ItemProducao(refrigerante, 3))).isEmpty());
    }

    @Test
    void cancelamentoRegistraPerdaSemDevolverOEstoque() {
        service.baixarEstoque(10, pedidoGrande());

        BigDecimal valorPerdido = service.registrarPerdaPorCancelamento(10);

        assertValor("19.60", valorPerdido);
        assertValor("200", estoqueDe(farinha));
        for (MovimentacaoEstoque saida : estoque.listarSaidasDoPedido(10)) {
            assertEquals(MotivoMovimentacao.PERDA, saida.getMotivoMovimentacao());
        }
        assertThrows(RegraDeNegocioException.class, () -> service.baixarEstoque(10, pedidoGrande()));
    }

    @Test
    void cancelamentoSemBaixaDaErro() {
        assertThrows(RegraDeNegocioException.class, () -> service.registrarPerdaPorCancelamento(10));
    }
}

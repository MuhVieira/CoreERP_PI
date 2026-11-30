package coreerp.pedido.service;

import coreerp.cliente.model.Cliente;
import coreerp.comum.RegraDeNegocioException;
import coreerp.insumo.model.Insumo;
import coreerp.insumo.model.MovimentacaoEstoque;
import coreerp.insumo.service.EstoqueInsumoService;
import coreerp.insumo.service.EstoqueInsumoServiceImpl;
import coreerp.pedido.dao.PedidoEmMemoriaDAO;
import coreerp.pedido.FormaEntrega;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.TipoPedido;
import coreerp.pedido.model.ItemPedido;
import coreerp.pedido.model.Pedido;
import coreerp.producao.model.FaltaInsumo;
import coreerp.producao.service.BaixaEstoqueService;
import coreerp.produto.dao.ProdutoEmMemoriaDAO;
import coreerp.produto.model.ItemReceita;
import coreerp.produto.model.Produto;
import coreerp.usuario.service.CenarioDeUsuarios;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes da produção do pedido pela ficha técnica, com o {@link BaixaEstoqueService} e o estoque
 * de insumos de verdade num banco H2 em memória.
 */
class ProducaoPelaFichaTecnicaTest {

    private final CenarioDeUsuarios usuarios = new CenarioDeUsuarios();

    private static final int ID_PEDIDO = 10;

    private SessionFactory sessionFactory;
    private EstoqueInsumoService estoque;
    private ProducaoPelaFichaTecnica producao;
    private Insumo farinha;
    private Insumo ovo;
    private Produto bolo;
    private Produto torta;

    @BeforeEach
    void prepararDados() {
        Configuration configuracao = new Configuration();
        configuracao.addAnnotatedClass(Insumo.class);
        configuracao.addAnnotatedClass(MovimentacaoEstoque.class);
        configuracao.setProperty("hibernate.connection.driver_class", "org.h2.Driver");
        configuracao.setProperty("hibernate.connection.url",
                "jdbc:h2:mem:producao_pedido_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
        configuracao.setProperty("hibernate.connection.username", "sa");
        configuracao.setProperty("hibernate.connection.password", "");
        configuracao.setProperty("hibernate.hbm2ddl.auto", "create-drop");
        sessionFactory = configuracao.buildSessionFactory();
        estoque = new EstoqueInsumoServiceImpl(sessionFactory);

        farinha = novoInsumo("Farinha de trigo", "g", "1000", "0.0065");
        ovo = novoInsumo("Ovo", "un", "12", "0.80");

        ProdutoEmMemoriaDAO produtos = new ProdutoEmMemoriaDAO();
        bolo = new Produto(0, "Bolo simples", new BigDecimal("60.00"));
        bolo.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("300")));
        bolo.adicionarItemReceita(new ItemReceita(ovo, new BigDecimal("3")));
        produtos.salvar(bolo);
        torta = new Produto(0, "Torta de limão", new BigDecimal("80.00"));
        torta.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("200")));
        torta.adicionarItemReceita(new ItemReceita(ovo, new BigDecimal("2")));
        produtos.salvar(torta);

        producao = new ProducaoPelaFichaTecnica(produtos, new BaixaEstoqueService(estoque));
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

    private static Pedido pedidoCom(ItemPedido... itens) {
        Pedido pedido = new Pedido();
        pedido.setIdPedido(ID_PEDIDO);
        for (ItemPedido item : itens) {
            pedido.adicionarItem(item);
        }
        return pedido;
    }

    private ItemPedido item(Produto produto, int quantidade) {
        return new ItemPedido(produto.getIdProduto(), quantidade, produto.getPrecoUnitario());
    }

    private static void assertValor(String esperado, BigDecimal obtido) {
        assertEquals(0, new BigDecimal(esperado).compareTo(obtido),
                "esperado " + esperado + ", obtido " + obtido);
    }

    @Test
    void estoqueSuficienteNaoTemFaltas() {
        assertTrue(producao.verificarFaltas(pedidoCom(item(bolo, 1), item(torta, 1))).isEmpty());
    }

    @Test
    void verificarFaltasUsaAQuantidadeDoItemSemMexerNoEstoque() {
        List<FaltaInsumo> faltas = producao.verificarFaltas(pedidoCom(item(bolo, 4)));

        assertEquals(1, faltas.size());
        assertEquals("Farinha de trigo", faltas.get(0).nomeInsumo());
        assertValor("1200", faltas.get(0).necessario());
        assertValor("200", faltas.get(0).faltante());
        assertValor("1000", estoqueDe(farinha));
    }

    @Test
    void baixarEstoqueDescontaAFichaTecnicaDeCadaItemNoPedido() {
        producao.baixarEstoque(pedidoCom(item(bolo, 2), item(torta, 1)));

        assertValor("200", estoqueDe(farinha));
        assertValor("4", estoqueDe(ovo));
        assertEquals(2, estoque.listarSaidasDoPedido(ID_PEDIDO).size());
    }

    @Test
    void produtoQueNaoExisteDaErroSemMexerNoEstoque() {
        Pedido pedido = pedidoCom(item(bolo, 1), new ItemPedido(99, 1, new BigDecimal("10.00")));

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> producao.baixarEstoque(pedido));

        assertEquals("O produto com ID 99 do pedido #" + ID_PEDIDO + " não está cadastrado.", erro.getMessage());
        assertValor("1000", estoqueDe(farinha));
        assertTrue(estoque.listarSaidasDoPedido(ID_PEDIDO).isEmpty());
    }

    @Test
    void registrarPerdaDevolveOCustoDosInsumosBaixados() {
        producao.baixarEstoque(pedidoCom(item(bolo, 2), item(torta, 1)));

        assertValor("11.60", producao.registrarPerda(ID_PEDIDO));
        assertValor("200", estoqueDe(farinha));
    }

    @Test
    void pedidoServiceLiberaECancelaComOEstoqueDeVerdade() {
        PedidoService service = new PedidoService(new PedidoEmMemoriaDAO(), new PagamentosFalsos(), producao,
                new ParametrosDoPedido(new BigDecimal("50"), new BigDecimal("500.00")), usuarios.dao,
                Clock.systemDefaultZone());
        Pedido pedido = new Pedido();
        pedido.adicionarItem(item(bolo, 2));
        pedido.setCliente(new Cliente("Ana Paula Ribeiro", "32165498791", LocalDate.of(1990, 4, 12)));
        pedido.setTipoPedido(TipoPedido.BALCAO);
        pedido.setFormaEntrega(FormaEntrega.RETIRADA);
        int idPedido = service.registrar(pedido).getIdPedido();

        service.liberarParaProducao(idPedido, usuarios.lucas.getIdFuncionario(), false);
        assertValor("400", estoqueDe(farinha));
        assertValor("6", estoqueDe(ovo));

        assertValor("8.70", service.cancelar(idPedido, usuarios.lucas.getIdFuncionario()));
        assertEquals(StatusPedido.CANCELADO, service.buscar(idPedido).getStatusPedido());
        assertValor("400", estoqueDe(farinha));
    }
}

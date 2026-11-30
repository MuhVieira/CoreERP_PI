package coreerp.produto.remoto;

import coreerp.comum.Rede;
import coreerp.insumo.model.Insumo;
import coreerp.comum.RegraDeNegocioException;
import coreerp.pedido.model.ItemPedido;
import coreerp.pedido.model.Pedido;
import coreerp.produto.ItemDaFichaDTO;
import coreerp.produto.ItemDaReceitaDTO;
import coreerp.produto.NovoProdutoDTO;
import coreerp.produto.ProdutoDTO;
import coreerp.produto.ProdutoRemoto;
import coreerp.produto.dao.ProdutoEmMemoriaDAO;
import coreerp.produto.model.ItemReceita;
import coreerp.produto.model.Produto;
import coreerp.produto.service.ProdutoService;
import coreerp.servidor.ServidorRmi;
import coreerp.usuario.Papel;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.service.CenarioDeUsuarios;
import coreerp.usuario.service.ConferenciaDePapel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.ServerSocket;
import java.rmi.registry.LocateRegistry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Os produtos lidos pela rede, com RMI de verdade numa porta livre: confere que o catálogo chega
 * em ordem alfabética, com o preço e o custo pela ficha técnica.
 */
class ProdutoPelaRedeTest {

    private ServidorRmi servidor;
    private ProdutoRemoto remoto;
    private ProdutoEmMemoriaDAO dao;
    private final Map<Integer, Insumo> insumos = new HashMap<>();
    private final List<String> log = new ArrayList<>();
    private final List<Pedido> pedidos = new ArrayList<>();
    private Funcionario gerente;
    private Funcionario atendente;
    private Insumo farinha;
    private Insumo ovo;

    @BeforeEach
    void subirServidor() throws Exception {
        dao = new ProdutoEmMemoriaDAO();
        CenarioDeUsuarios usuarios = new CenarioDeUsuarios();
        gerente = usuarios.gravar("José Almeida", "jose", "senha-do-jose", Papel.ADMINISTRATIVO);
        atendente = usuarios.gravar("Leonor Martins", "leonor", "senha-da-leonor", Papel.OPERACIONAL);
        farinha = insumo(1, "Farinha de trigo", "g", "0.0065");
        ovo = insumo(2, "Ovo", "un", "0.8500");
        int porta = portaLivre();
        servidor = ServidorRmi.iniciar(porta);
        servidor.publicar(ProdutoRemoto.class, new ProdutoRemotoImpl(new ProdutoService(dao), insumos::get,
                new ConferenciaDePapel(usuarios.dao), (id, acao) -> log.add(id + ": " + acao), () -> pedidos));
        remoto = (ProdutoRemoto) LocateRegistry.getRegistry("localhost", porta)
                .lookup(Rede.nomeNoRegistro(ProdutoRemoto.class));
    }

    @AfterEach
    void derrubarServidor() {
        servidor.close();
    }

    @Test
    void semProdutosChegaUmaListaVazia() throws Exception {
        assertEquals(List.of(), remoto.listarProdutos());
    }

    @Test
    void oCatalogoChegaEmOrdemAlfabeticaComOPrecoEOCustoDaFicha() throws Exception {
        Produto torta = new Produto(0, "Torta de limão", new BigDecimal("95.00"));
        Produto bolo = new Produto(0, "Bolo de pote", new BigDecimal("14.00"));
        bolo.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("300")));
        bolo.adicionarItemReceita(new ItemReceita(ovo, new BigDecimal("2")));
        dao.salvar(torta);
        dao.salvar(bolo);

        List<ProdutoDTO> catalogo = remoto.listarProdutos();

        assertEquals(List.of(
                new ProdutoDTO(bolo.getIdProduto(), "Bolo de pote", new BigDecimal("14.00"), new BigDecimal("3.65"), 2),
                new ProdutoDTO(torta.getIdProduto(), "Torta de limão", new BigDecimal("95.00"), new BigDecimal("0.00"), 0)),
                catalogo);
    }

    @Test
    void aOrdemIgnoraAcentoEMaiuscula() throws Exception {
        dao.salvar(new Produto(0, "Éclair", new BigDecimal("9.00")));
        dao.salvar(new Produto(0, "brigadeiro", new BigDecimal("3.00")));
        dao.salvar(new Produto(0, "Doce de leite", new BigDecimal("12.00")));

        assertEquals(List.of("brigadeiro", "Doce de leite", "Éclair"),
                remoto.listarProdutos().stream().map(ProdutoDTO::nome).toList());
    }

    @Test
    void aFichaTecnicaChegaDoInsumoQueMaisPesaParaOQueMenosPesa() throws Exception {
        Produto bolo = new Produto(0, "Bolo de pote", new BigDecimal("14.00"));
        bolo.adicionarItemReceita(new ItemReceita(ovo, new BigDecimal("2")));
        bolo.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("300")));
        dao.salvar(bolo);

        assertEquals(List.of(
                new ItemDaFichaDTO(1, "Farinha de trigo", "g", new BigDecimal("300"), new BigDecimal("0.0065"), new BigDecimal("1.95")),
                new ItemDaFichaDTO(2, "Ovo", "un", new BigDecimal("2"), new BigDecimal("0.8500"), new BigDecimal("1.70"))),
                remoto.fichaTecnica(bolo.getIdProduto()));
    }

    @Test
    void fichaDeProdutoQueNaoExisteAvisaComMensagem() {
        assertEquals("O produto #99 não foi encontrado.",
                assertThrows(RegraDeNegocioException.class, () -> remoto.fichaTecnica(99)).getMessage());
    }

    @Test
    void gerenteCadastraProdutoComAFichaEOLogRegistra() throws Exception {
        ProdutoDTO gravado = remoto.cadastrarProduto(gerente.getIdFuncionario(), new NovoProdutoDTO(" Bolo de pote ",
                new BigDecimal("14"), List.of(new ItemDaReceitaDTO(1, new BigDecimal("300")),
                new ItemDaReceitaDTO(2, new BigDecimal("2")))));

        assertEquals(new ProdutoDTO(gravado.id(), "Bolo de pote", new BigDecimal("14.00"), new BigDecimal("3.65"), 2),
                gravado);
        assertEquals(List.of(gerente.getIdFuncionario() + ": Cadastrou o produto Bolo de pote por R$ 14,00 com "
                + "2 insumos na ficha"), log);
        assertEquals(2, remoto.fichaTecnica(gravado.id()).size());
    }

    @Test
    void atendenteNaoCadastraNemAlteraProduto() {
        NovoProdutoDTO bolo = new NovoProdutoDTO("Bolo de pote", new BigDecimal("14.00"), List.of());
        assertEquals("Só um usuário Administrativo pode cadastrar produtos.", assertThrows(
                RegraDeNegocioException.class, () -> remoto.cadastrarProduto(atendente.getIdFuncionario(), bolo))
                .getMessage());
        assertEquals("Só um usuário Administrativo pode alterar produtos.", assertThrows(
                RegraDeNegocioException.class, () -> remoto.atualizarProduto(atendente.getIdFuncionario(), 1, bolo))
                .getMessage());
        assertTrue(dao.listarTodos().isEmpty());
        assertTrue(log.isEmpty());
    }

    @Test
    void fichaComInsumoQueNaoExisteRepetidoOuSemQuantidadeNaoGrava() {
        assertEquals("O insumo #9 da ficha não foi encontrado.", recusa(new NovoProdutoDTO("Bolo", BigDecimal.TEN,
                List.of(new ItemDaReceitaDTO(9, BigDecimal.ONE)))));
        assertEquals("O insumo \"Ovo\" aparece mais de uma vez na ficha técnica.", recusa(new NovoProdutoDTO("Bolo",
                BigDecimal.TEN, List.of(new ItemDaReceitaDTO(2, BigDecimal.ONE), new ItemDaReceitaDTO(2, BigDecimal.TEN)))));
        assertEquals("A quantidade de \"Ovo\" na ficha técnica deve ser maior que zero.", recusa(new NovoProdutoDTO(
                "Bolo", BigDecimal.TEN, List.of(new ItemDaReceitaDTO(2, BigDecimal.ZERO)))));
        assertEquals("O preço do produto deve ser maior que zero.", recusa(new NovoProdutoDTO("Bolo", BigDecimal.ZERO,
                List.of())));
        assertTrue(dao.listarTodos().isEmpty());
    }

    @Test
    void gerenteAlteraOPrecoEAFichaEOLogMostraOPrecoAnterior() throws Exception {
        Produto bolo = new Produto(0, "Bolo de pote", new BigDecimal("14.00"));
        bolo.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("300")));
        dao.salvar(bolo);

        ProdutoDTO alterado = remoto.atualizarProduto(gerente.getIdFuncionario(), bolo.getIdProduto(),
                new NovoProdutoDTO("Bolo de pote", new BigDecimal("16.50"), List.of(
                        new ItemDaReceitaDTO(2, new BigDecimal("3")))));

        assertEquals(new ProdutoDTO(bolo.getIdProduto(), "Bolo de pote", new BigDecimal("16.50"),
                new BigDecimal("2.55"), 1), alterado);
        assertEquals(List.of(gerente.getIdFuncionario() + ": Alterou o produto Bolo de pote: preço R$ 14,00 → "
                + "R$ 16,50, 1 insumo na ficha"), log);
        assertEquals("O produto #99 não foi encontrado.", assertThrows(RegraDeNegocioException.class,
                () -> remoto.atualizarProduto(gerente.getIdFuncionario(), 99, new NovoProdutoDTO("X", BigDecimal.ONE,
                        List.of()))).getMessage());
    }

    @Test
    void gerenteExcluiOProdutoQueNuncaFoiVendidoEOLogRegistra() throws Exception {
        Produto bolo = new Produto(0, "Bolo de pote", new BigDecimal("14.00"));
        bolo.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("300")));
        dao.salvar(bolo);

        remoto.excluirProduto(gerente.getIdFuncionario(), bolo.getIdProduto());

        assertEquals(List.of(), remoto.listarProdutos());
        assertEquals(List.of(gerente.getIdFuncionario() + ": Excluiu o produto Bolo de pote (sem pedidos), com "
                + "1 insumo na ficha"), log);
    }

    @Test
    void produtoVendidoNaoSaiEAtendenteNaoExclui() throws Exception {
        Produto bolo = new Produto(0, "Bolo de pote", new BigDecimal("14.00"));
        dao.salvar(bolo);
        for (int id = 1; id <= 2; id++) {
            Pedido pedido = new Pedido();
            pedido.setIdPedido(id);
            pedido.adicionarItem(new ItemPedido(bolo.getIdProduto(), 1, new BigDecimal("14.00")));
            pedidos.add(pedido);
        }

        assertEquals("Bolo de pote aparece em 2 pedidos e não pode ser excluído: o pedido guarda o produto vendido "
                + "e o preço da época (RN14).", assertThrows(RegraDeNegocioException.class,
                () -> remoto.excluirProduto(gerente.getIdFuncionario(), bolo.getIdProduto())).getMessage());
        assertEquals("Só um usuário Administrativo pode excluir produtos.", assertThrows(RegraDeNegocioException.class,
                () -> remoto.excluirProduto(atendente.getIdFuncionario(), bolo.getIdProduto())).getMessage());
        assertEquals("O produto #99 não foi encontrado.", assertThrows(RegraDeNegocioException.class,
                () -> remoto.excluirProduto(gerente.getIdFuncionario(), 99)).getMessage());
        assertEquals(1, remoto.listarProdutos().size());
        assertTrue(log.isEmpty());
    }

    private String recusa(NovoProdutoDTO novo) {
        return assertThrows(RegraDeNegocioException.class,
                () -> remoto.cadastrarProduto(gerente.getIdFuncionario(), novo)).getMessage();
    }

    private Insumo insumo(int id, String nome, String unidade, String custo) {
        Insumo insumo = new Insumo(nome, unidade, BigDecimal.ZERO, new BigDecimal(custo));
        insumo.setIdInsumo(id);
        insumos.put(id, insumo);
        return insumo;
    }

    private static int portaLivre() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}

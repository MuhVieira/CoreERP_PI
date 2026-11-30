package coreerp.produto.remoto;

import coreerp.comum.Rede;
import coreerp.insumo.model.Insumo;
import coreerp.comum.RegraDeNegocioException;
import coreerp.produto.ItemDaFichaDTO;
import coreerp.produto.ProdutoDTO;
import coreerp.produto.ProdutoRemoto;
import coreerp.produto.dao.ProdutoEmMemoriaDAO;
import coreerp.produto.model.ItemReceita;
import coreerp.produto.model.Produto;
import coreerp.produto.service.ProdutoService;
import coreerp.servidor.ServidorRmi;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.ServerSocket;
import java.rmi.registry.LocateRegistry;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Os produtos lidos pela rede, com RMI de verdade numa porta livre: confere que o catálogo chega
 * em ordem alfabética, com o preço e o custo pela ficha técnica.
 */
class ProdutoPelaRedeTest {

    private ServidorRmi servidor;
    private ProdutoRemoto remoto;
    private ProdutoEmMemoriaDAO dao;

    @BeforeEach
    void subirServidor() throws Exception {
        dao = new ProdutoEmMemoriaDAO();
        int porta = portaLivre();
        servidor = ServidorRmi.iniciar(porta);
        servidor.publicar(ProdutoRemoto.class, new ProdutoRemotoImpl(new ProdutoService(dao)));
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
        Insumo farinha = new Insumo("Farinha de trigo", "g", new BigDecimal("1000"), new BigDecimal("0.0065"));
        Insumo ovo = new Insumo("Ovo", "un", new BigDecimal("12"), new BigDecimal("0.8500"));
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
        Insumo farinha = new Insumo("Farinha de trigo", "g", new BigDecimal("1000"), new BigDecimal("0.0065"));
        Insumo ovo = new Insumo("Ovo", "un", new BigDecimal("12"), new BigDecimal("0.8500"));
        Produto bolo = new Produto(0, "Bolo de pote", new BigDecimal("14.00"));
        bolo.adicionarItemReceita(new ItemReceita(ovo, new BigDecimal("2")));
        bolo.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("300")));
        dao.salvar(bolo);

        assertEquals(List.of(
                new ItemDaFichaDTO("Farinha de trigo", "g", new BigDecimal("300"), new BigDecimal("0.0065"), new BigDecimal("1.95")),
                new ItemDaFichaDTO("Ovo", "un", new BigDecimal("2"), new BigDecimal("0.8500"), new BigDecimal("1.70"))),
                remoto.fichaTecnica(bolo.getIdProduto()));
    }

    @Test
    void fichaDeProdutoQueNaoExisteAvisaComMensagem() {
        assertEquals("O produto #99 não foi encontrado.",
                assertThrows(RegraDeNegocioException.class, () -> remoto.fichaTecnica(99)).getMessage());
    }

    private static int portaLivre() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}

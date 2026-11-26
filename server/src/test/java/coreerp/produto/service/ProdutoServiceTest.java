package coreerp.produto.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.produto.dao.ProdutoEmMemoriaDAO;
import coreerp.produto.model.ItemReceita;
import coreerp.produto.model.Produto;
import coreerp.insumo.model.Insumo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ProdutoServiceTest {

    private ProdutoService service;
    private Insumo farinha;
    private Insumo ovo;

    @BeforeEach
    void prepararDados() {
        service = new ProdutoService(new ProdutoEmMemoriaDAO());
        farinha = insumo(1, "Farinha de trigo", "g", "0.0065");
        ovo = insumo(2, "Ovo", "un", "0.80");
    }

    private static Insumo insumo(int id, String nome, String unidade, String custoUnitario) {
        Insumo insumo = new Insumo(nome, unidade, BigDecimal.ZERO, new BigDecimal(custoUnitario));
        insumo.setIdInsumo(id);
        return insumo;
    }

    private Produto boloComFichaTecnica() {
        Produto bolo = new Produto(0, "Bolo simples", new BigDecimal("60.00"));
        bolo.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("300")));
        bolo.adicionarItemReceita(new ItemReceita(ovo, new BigDecimal("3")));
        return bolo;
    }

    @Test
    void salvarProdutoValidoGuardaEDefineId() {
        Produto bolo = boloComFichaTecnica();

        service.salvar(bolo);

        assertEquals(1, bolo.getIdProduto());
        assertEquals(1, service.listarTodos().size());
    }

    @Test
    void nomeVazioDaErro() {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> service.salvar(new Produto(0, "   ", new BigDecimal("10.00"))));

        assertEquals("O nome do produto não pode estar vazio.", erro.getMessage());
        assertThrows(RegraDeNegocioException.class,
                () -> service.salvar(new Produto(0, null, new BigDecimal("10.00"))));
    }

    @Test
    void precoZeroOuNegativoDaErro() {
        assertThrows(RegraDeNegocioException.class,
                () -> service.salvar(new Produto(0, "Pudim", BigDecimal.ZERO)));
        assertThrows(RegraDeNegocioException.class,
                () -> service.salvar(new Produto(0, "Pudim", new BigDecimal("-5.00"))));
    }

    @Test
    void nomeRepetidoDaErroMesmoComMaiusculasDiferentes() {
        service.salvar(boloComFichaTecnica());

        assertThrows(RegraDeNegocioException.class,
                () -> service.salvar(new Produto(0, "BOLO simples", new BigDecimal("50.00"))));
    }

    @Test
    void quantidadeZeroNaFichaTecnicaDaErro() {
        Produto pudim = new Produto(0, "Pudim", new BigDecimal("30.00"));
        pudim.adicionarItemReceita(new ItemReceita(ovo, BigDecimal.ZERO));

        assertThrows(RegraDeNegocioException.class, () -> service.salvar(pudim));
    }

    @Test
    void insumoRepetidoNaFichaTecnicaDaErro() {
        Produto pudim = new Produto(0, "Pudim", new BigDecimal("30.00"));
        pudim.adicionarItemReceita(new ItemReceita(ovo, new BigDecimal("2")));
        pudim.adicionarItemReceita(new ItemReceita(ovo, new BigDecimal("1")));

        assertThrows(RegraDeNegocioException.class, () -> service.salvar(pudim));
    }

    @Test
    void atualizarComNomeDeOutroProdutoDaErro() {
        service.salvar(boloComFichaTecnica());
        service.salvar(new Produto(0, "Torta de limão", new BigDecimal("80.00")));

        Produto tortaRenomeada = new Produto(2, "Bolo simples", new BigDecimal("80.00"));

        assertThrows(RegraDeNegocioException.class, () -> service.atualizar(tortaRenomeada));
    }

    @Test
    void atualizarMantendoOProprioNomeFunciona() {
        service.salvar(new Produto(0, "Torta de limão", new BigDecimal("80.00")));

        service.atualizar(new Produto(1, "Torta de limão", new BigDecimal("85.00")));

        assertEquals(0, new BigDecimal("85.00").compareTo(service.buscarPorId(1).getPrecoUnitario()));
    }

    @Test
    void deletarProdutoInexistenteDaErro() {
        assertThrows(RegraDeNegocioException.class, () -> service.deletar(99));
    }

    @Test
    void calcularCustoPeloIdDoProduto() {
        service.salvar(boloComFichaTecnica());

        assertEquals(0, new BigDecimal("4.35").compareTo(service.calcularCusto(1)));
    }
}
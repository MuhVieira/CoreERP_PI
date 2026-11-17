package org.example.produto.dao;

import org.example.produto.model.Produto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProdutoEmMemoriaDAOTest {

    private ProdutoDAO dao;
    private Produto bolo;
    private Produto torta;

    @BeforeEach
    void prepararDados() {
        dao = new ProdutoEmMemoriaDAO();
        bolo = new Produto(0, "Bolo de chocolate", new BigDecimal("60.00"));
        torta = new Produto(0, "Torta de limão", new BigDecimal("80.00"));
    }

    @Test
    void salvarDefineIdsEmSequencia() {
        dao.salvar(bolo);
        dao.salvar(torta);

        assertEquals(1, bolo.getIdProduto());
        assertEquals(2, torta.getIdProduto());
    }

    @Test
    void buscarPorIdDevolveOProdutoOuNull() {
        dao.salvar(bolo);

        assertSame(bolo, dao.buscarPorId(1));
        assertNull(dao.buscarPorId(99));
    }

    @Test
    void buscarPorNomeIgnoraMaiusculasEEspacos() {
        dao.salvar(bolo);

        assertSame(bolo, dao.buscarPorNome("  bolo DE chocolate "));
        assertNull(dao.buscarPorNome("Pudim"));
    }

    @Test
    void atualizarTrocaOsDadosDoProduto() {
        dao.salvar(bolo);

        dao.atualizar(new Produto(1, "Bolo de chocolate grande", new BigDecimal("90.00")));

        assertEquals("Bolo de chocolate grande", dao.buscarPorId(1).getNome());
    }

    @Test
    void atualizarProdutoInexistenteDaErro() {
        Produto inexistente = new Produto(42, "Pudim", new BigDecimal("30.00"));

        assertThrows(IllegalArgumentException.class, () -> dao.atualizar(inexistente));
    }

    @Test
    void deletarTiraOProdutoDaLista() {
        dao.salvar(bolo);
        dao.salvar(torta);

        dao.deletar(1);

        List<Produto> produtos = dao.listarTodos();
        assertEquals(1, produtos.size());
        assertSame(torta, produtos.get(0));
    }
}
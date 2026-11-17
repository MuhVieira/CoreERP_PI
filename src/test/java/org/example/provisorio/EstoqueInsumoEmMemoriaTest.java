package org.example.provisorio;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EstoqueInsumoEmMemoriaTest {

    private EstoqueInsumoEmMemoria estoque;

    @BeforeEach
    void prepararDados() {
        estoque = new EstoqueInsumoEmMemoria();
        estoque.adicionarInsumo(new Insumo(1, "Farinha de trigo", "g", new BigDecimal("1000"), new BigDecimal("0.0065")));
        estoque.adicionarInsumo(new Insumo(2, "Ovo", "un", new BigDecimal("2"), new BigDecimal("0.80")));
    }

    private static void assertValor(String esperado, BigDecimal obtido) {
        assertEquals(0, new BigDecimal(esperado).compareTo(obtido),
                "esperado " + esperado + ", obtido " + obtido);
    }

    @Test
    void buscarInsumoDevolveOInsumoOuNull() {
        assertEquals("Ovo", estoque.buscarInsumo(2).getNome());
        assertNull(estoque.buscarInsumo(99));
    }

    @Test
    void registrarSaidaDescontaDoEstoque() {
        estoque.registrarSaida(1, new BigDecimal("300"), MotivoMovimentacao.PRODUCAO, 10);

        assertValor("700", estoque.buscarInsumo(1).getQuantidadeEstoque());
    }

    @Test
    void registrarSaidaGuardaAMovimentacao() {
        estoque.registrarSaida(1, new BigDecimal("300"), MotivoMovimentacao.PRODUCAO, 10);

        List<MovimentacaoEstoque> saidas = estoque.listarSaidasDoPedido(10);
        assertEquals(1, saidas.size());
        assertEquals(1, saidas.get(0).idInsumo());
        assertValor("300", saidas.get(0).quantidade());
        assertEquals(MotivoMovimentacao.PRODUCAO, saidas.get(0).motivo());
        assertNotNull(saidas.get(0).dataHora());
    }

    @Test
    void saidaMaiorQueOEstoqueDeixaNegativoSemBloquear() {
        estoque.registrarSaida(2, new BigDecimal("3"), MotivoMovimentacao.PRODUCAO, 10);

        assertValor("-1", estoque.buscarInsumo(2).getQuantidadeEstoque());
    }

    @Test
    void listarSaidasTrazSoAsDoPedido() {
        estoque.registrarSaida(1, new BigDecimal("300"), MotivoMovimentacao.PRODUCAO, 10);
        estoque.registrarSaida(2, new BigDecimal("1"), MotivoMovimentacao.PRODUCAO, 10);
        estoque.registrarSaida(1, new BigDecimal("100"), MotivoMovimentacao.PRODUCAO, 11);

        assertEquals(2, estoque.listarSaidasDoPedido(10).size());
        assertEquals(1, estoque.listarSaidasDoPedido(11).size());
        assertTrue(estoque.listarSaidasDoPedido(12).isEmpty());
    }

    @Test
    void saidaDeInsumoInexistenteDaErro() {
        assertThrows(IllegalArgumentException.class,
                () -> estoque.registrarSaida(99, BigDecimal.ONE, MotivoMovimentacao.PRODUCAO, 10));
    }

    @Test
    void saidaComQuantidadeZeroOuNegativaDaErro() {
        assertThrows(IllegalArgumentException.class,
                () -> estoque.registrarSaida(1, BigDecimal.ZERO, MotivoMovimentacao.PRODUCAO, 10));
        assertThrows(IllegalArgumentException.class,
                () -> estoque.registrarSaida(1, new BigDecimal("-5"), MotivoMovimentacao.PRODUCAO, 10));
    }

    @Test
    void reclassificarComoPerdaTrocaOMotivoSemMexerNoEstoque() {
        estoque.registrarSaida(1, new BigDecimal("300"), MotivoMovimentacao.PRODUCAO, 10);
        estoque.registrarSaida(1, new BigDecimal("100"), MotivoMovimentacao.PRODUCAO, 11);

        estoque.reclassificarComoPerda(10);

        assertEquals(MotivoMovimentacao.PERDA, estoque.listarSaidasDoPedido(10).get(0).motivo());
        assertEquals(MotivoMovimentacao.PRODUCAO, estoque.listarSaidasDoPedido(11).get(0).motivo());
        assertValor("600", estoque.buscarInsumo(1).getQuantidadeEstoque());
    }
}

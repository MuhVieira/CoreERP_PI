package coreerp.produto;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TelaProdutosTest {

    private static ProdutoDTO produto(String preco, String custo) {
        return new ProdutoDTO(1, "Bolo de pote", new BigDecimal(preco), new BigDecimal(custo), 2);
    }

    @Test
    void margemEPrecoMenosCustoSobreOPreco() {
        assertEquals(new BigDecimal("73.9"), TelaProdutos.margem(produto("14.00", "3.65")));
    }

    @Test
    void produtoSemPrecoTemMargemZero() {
        assertEquals(BigDecimal.ZERO, TelaProdutos.margem(produto("0.00", "3.65")));
    }

    @Test
    void margemAbaixoDaReferenciaAparece() {
        assertTrue(TelaProdutos.margemBaixa(produto("10.00", "4.60"), new BigDecimal("55")));
        assertFalse(TelaProdutos.margemBaixa(produto("10.00", "4.50"), new BigDecimal("55")));
        assertFalse(TelaProdutos.margemBaixa(produto("10.00", "4.60"), new BigDecimal("40")));
    }
}

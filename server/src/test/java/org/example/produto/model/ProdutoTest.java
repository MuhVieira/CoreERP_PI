package org.example.produto.model;

import org.example.provisorio.Insumo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ProdutoTest {

    private Insumo farinha;
    private Insumo ovo;
    private Produto bolo;

    @BeforeEach
    void prepararDados() {
        farinha = new Insumo(1, "Farinha de trigo", "g", new BigDecimal("5000"), new BigDecimal("0.0065"));
        ovo = new Insumo(2, "Ovo", "un", new BigDecimal("30"), new BigDecimal("0.80"));
        bolo = new Produto(1, "Bolo simples", new BigDecimal("60.00"));
    }

    private static void assertValor(String esperado, BigDecimal obtido) {
        assertEquals(0, new BigDecimal(esperado).compareTo(obtido),
                "esperado " + esperado + ", obtido " + obtido);
    }

    @Test
    void produtoSemFichaTecnicaCustaZero() {
        assertValor("0", bolo.calcularCusto());
    }

    @Test
    void custoDoItemEhQuantidadeVezesCustoUnitario() {
        ItemReceita item = new ItemReceita(farinha, new BigDecimal("300"));

        assertValor("1.95", item.calcularCusto());
    }

    @Test
    void custoDoProdutoEhASomaDosItens() {
        bolo.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("300")));
        bolo.adicionarItemReceita(new ItemReceita(ovo, new BigDecimal("3")));

        assertValor("4.35", bolo.calcularCusto());
    }

    @Test
    void removerItemTiraOCustoDele() {
        ItemReceita itemOvo = new ItemReceita(ovo, new BigDecimal("3"));
        bolo.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("300")));
        bolo.adicionarItemReceita(itemOvo);

        bolo.removerItemReceita(itemOvo);

        assertValor("1.95", bolo.calcularCusto());
        assertEquals(1, bolo.getItensReceita().size());
    }

    @Test
    void fichaTecnicaNaoPodeSerAlteradaPorFora() {
        assertThrows(UnsupportedOperationException.class,
                () -> bolo.getItensReceita().add(new ItemReceita(ovo, BigDecimal.ONE)));
    }
}
package coreerp.produto.model;

import coreerp.insumo.model.Insumo;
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
        farinha = insumo(1, "Farinha de trigo", "g", "0.0065");
        ovo = insumo(2, "Ovo", "un", "0.80");
        bolo = new Produto(1, "Bolo simples", new BigDecimal("60.00"));
    }

    private static Insumo insumo(int id, String nome, String unidade, String custoUnitario) {
        Insumo insumo = new Insumo(nome, unidade, BigDecimal.ZERO, new BigDecimal(custoUnitario));
        insumo.setIdInsumo(id);
        return insumo;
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
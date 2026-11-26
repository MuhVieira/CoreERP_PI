package coreerp.pedido.model;
import coreerp.comum.RegraDeNegocioException;
import coreerp.pedido.enums.TipoPersonalizacao;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;

//------------------------------------------

class ItemPedidoTest {

    private static final int ID_BOLO = 1;
    private static final int ID_CEBOLA = 10;
    private static final int ID_CHOCOLATE = 11;

    private Personalizacao adicionar(int idInsumo, String precoAdicional) {
        return new Personalizacao(idInsumo, "Chocolate", TipoPersonalizacao.ADICIONAR, new BigDecimal("1"), new BigDecimal(precoAdicional));
    }

    private Personalizacao remover(int idInsumo) {
        return new Personalizacao(idInsumo, "Cebola", TipoPersonalizacao.REMOVER, new BigDecimal("1"), BigDecimal.ZERO);
    }

//------------------------------------------

    @Test
    void subtotalSemPersonalizacaoEPrecoVezesQuantidade() {
        ItemPedido item = new ItemPedido(ID_BOLO, 2, new BigDecimal("10.50"));

        assertEquals(new BigDecimal("21.00"), item.calcularSubtotal());
    }

    @Test
    void adicionarIngredienteSomaOPrecoEmCadaUnidade() {
        ItemPedido item = new ItemPedido(ID_BOLO, 2, new BigDecimal("10.00"));

        item.adicionarPersonalizacao(adicionar(ID_CHOCOLATE, "3.50"));

        assertEquals(new BigDecimal("27.00"), item.calcularSubtotal());
    }

    @Test
    void removerIngredienteNaoMudaOPrecoPorPadrao() {
        ItemPedido item = new ItemPedido(ID_BOLO, 2, new BigDecimal("10.00"));

        item.adicionarPersonalizacao(remover(ID_CEBOLA));

        assertEquals(new BigDecimal("20.00"), item.calcularSubtotal());
    }

    @Test
    void variasPersonalizacoesEntramTodasNoSubtotal() {
        ItemPedido item = new ItemPedido(ID_BOLO, 3, new BigDecimal("8.00"));

        item.adicionarPersonalizacao(adicionar(ID_CHOCOLATE, "2.00"));
        item.adicionarPersonalizacao(adicionar(ID_CHOCOLATE, "0.50"));
        item.adicionarPersonalizacao(remover(ID_CEBOLA));

        assertEquals(new BigDecimal("31.50"), item.calcularSubtotal());
        assertEquals(3, item.getPersonalizacoes().size());
    }

    @Test
    void subtotalSempreTemDuasCasasDecimais() {
        ItemPedido item = new ItemPedido(ID_BOLO, 1, new BigDecimal("5"));

        assertEquals(new BigDecimal("5.00"), item.calcularSubtotal());
    }

    @Test
    void oAdicionalEntraNoPrecoDeVendaDaUnidade() {
        ItemPedido item = new ItemPedido(ID_BOLO, 2, new BigDecimal("10.00"));

        item.adicionarPersonalizacao(adicionar(ID_CHOCOLATE, "3.50"));

        assertEquals(new BigDecimal("13.50"), item.getPrecoUnitario());
    }

    @Test
    void personalizacoesFicamEscritasNaObservacao() {
        ItemPedido item = new ItemPedido(ID_BOLO, 1, new BigDecimal("10.00"));

        item.adicionarPersonalizacao(adicionar(ID_CHOCOLATE, "3.50"));
        item.adicionarPersonalizacao(remover(ID_CEBOLA));

        assertEquals("com Chocolate; sem Cebola", item.getObservacao());
    }

    @Test
    void anotarJuntaARestricaoAsPersonalizacoes() {
        ItemPedido item = new ItemPedido(ID_BOLO, 1, new BigDecimal("10.00"));

        item.anotar("  sem lactose ");
        item.adicionarPersonalizacao(remover(ID_CEBOLA));

        assertEquals("sem lactose; sem Cebola", item.getObservacao());
    }

    @Test
    void itemSemAnotacaoNaoTemObservacao() {
        assertNull(new ItemPedido(ID_BOLO, 1, new BigDecimal("10.00")).getObservacao());
    }

    @Test
    void anotacaoVaziaDaErro() {
        ItemPedido item = new ItemPedido(ID_BOLO, 1, new BigDecimal("10.00"));

        assertThrows(RegraDeNegocioException.class, () -> item.anotar(null));
        assertThrows(RegraDeNegocioException.class, () -> item.anotar("   "));
        assertNull(item.getObservacao());
    }

    @Test
    void observacaoComMaisDe200CaracteresDaErroSemMudarOItem() {
        ItemPedido item = new ItemPedido(ID_BOLO, 1, new BigDecimal("10.00"));
        item.anotar("a".repeat(195));

        assertThrows(RegraDeNegocioException.class, () -> item.adicionarPersonalizacao(adicionar(ID_CHOCOLATE, "3.50")));
        assertEquals(195, item.getObservacao().length());
        assertEquals(new BigDecimal("10.00"), item.getPrecoUnitario());
        assertTrue(item.getPersonalizacoes().isEmpty());
    }

//------------------------------------------

    @Test
    void quantidadeZeroOuNegativaDaErro() {
        assertThrows(RegraDeNegocioException.class, () -> new ItemPedido(ID_BOLO, 0, new BigDecimal("10.00")));
        assertThrows(RegraDeNegocioException.class, () -> new ItemPedido(ID_BOLO, -1, new BigDecimal("10.00")));
    }

    @Test
    void precoUnitarioVazioOuNegativoDaErro() {
        assertThrows(RegraDeNegocioException.class, () -> new ItemPedido(ID_BOLO, 1, null));
        assertThrows(RegraDeNegocioException.class, () -> new ItemPedido(ID_BOLO, 1, new BigDecimal("-0.01")));
    }

    @Test
    void personalizacaoVaziaDaErro() {
        ItemPedido item = new ItemPedido(ID_BOLO, 1, new BigDecimal("10.00"));

        assertThrows(RegraDeNegocioException.class, () -> item.adicionarPersonalizacao(null));
        assertTrue(item.getPersonalizacoes().isEmpty());
    }

    @Test
    void listaDePersonalizacoesNaoPodeSerAlteradaPorFora() {
        ItemPedido item = new ItemPedido(ID_BOLO, 1, new BigDecimal("10.00"));

        assertThrows(UnsupportedOperationException.class,
                () -> item.getPersonalizacoes().add(adicionar(ID_CHOCOLATE, "3.50")));
        assertEquals(new BigDecimal("10.00"), item.calcularSubtotal());
    }
}

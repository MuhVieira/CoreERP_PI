package coreerp.pedido;

import coreerp.parametro.ParametrosDoPedidoDTO;
import coreerp.produto.ProdutoDTO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TelaNovoPedidoTest {

    private static final ParametrosDoPedidoDTO TODA_ENCOMENDA_50 =
            new ParametrosDoPedidoDTO(new BigDecimal("50"), new BigDecimal("0.00"));
    private static final ParametrosDoPedidoDTO A_PARTIR_DE_500_COM_30_5 =
            new ParametrosDoPedidoDTO(new BigDecimal("30.50"), new BigDecimal("500.00"));

    private static ProdutoDTO produto(int id, String nome, String preco) {
        return new ProdutoDTO(id, nome, new BigDecimal(preco), BigDecimal.ZERO, 0);
    }

    @Test
    void oTotalESoASomaDosItensSemTaxaDeEntrega() {
        Map<ProdutoDTO, Integer> escolhidas = new LinkedHashMap<>();
        escolhidas.put(produto(1, "Bolo de pote", "14.00"), 6);
        escolhidas.put(produto(2, "Torta de limão", "95.00"), 1);

        assertEquals(new BigDecimal("179.00"), TelaNovoPedido.total(escolhidas));
        assertEquals(new BigDecimal("0.00"), TelaNovoPedido.total(Map.of()));
    }

    @Test
    void comValorMinimoZeroTodaEncomendaExigeOPercentualDoServidor() {
        assertTrue(TelaNovoPedido.exigeSinal(TipoPedido.ENCOMENDA, new BigDecimal("14.00"), TODA_ENCOMENDA_50));
        assertEquals(new BigDecimal("7.00"),
                TelaNovoPedido.sinalMinimo(TipoPedido.ENCOMENDA, new BigDecimal("14.00"), TODA_ENCOMENDA_50));
    }

    @Test
    void pedidoDeBalcaoNuncaExigeSinal() {
        assertFalse(TelaNovoPedido.exigeSinal(TipoPedido.BALCAO, new BigDecimal("2000.00"), TODA_ENCOMENDA_50));
        assertEquals(new BigDecimal("0.00"),
                TelaNovoPedido.sinalMinimo(TipoPedido.BALCAO, new BigDecimal("2000.00"), TODA_ENCOMENDA_50));
        assertEquals("Pedido de balcão não exige sinal",
                TelaNovoPedido.textoDaRegra(TipoPedido.BALCAO, new BigDecimal("2000.00"), TODA_ENCOMENDA_50));
    }

    @Test
    void aEncomendaExigeSinalAPartirDoValorMinimoInclusiveComoNoServidor() {
        assertFalse(TelaNovoPedido.exigeSinal(TipoPedido.ENCOMENDA, new BigDecimal("499.99"), A_PARTIR_DE_500_COM_30_5));
        assertTrue(TelaNovoPedido.exigeSinal(TipoPedido.ENCOMENDA, new BigDecimal("500.00"), A_PARTIR_DE_500_COM_30_5));
        assertEquals(new BigDecimal("152.50"),
                TelaNovoPedido.sinalMinimo(TipoPedido.ENCOMENDA, new BigDecimal("500.00"), A_PARTIR_DE_500_COM_30_5));
    }

    @Test
    void aRegraDoResumoMostraOPercentualEOValorMinimoDoServidor() {
        assertEquals("Encomenda: exige 30,5% antes da cozinha (RN02)",
                TelaNovoPedido.textoDaRegra(TipoPedido.ENCOMENDA, new BigDecimal("600.00"), A_PARTIR_DE_500_COM_30_5));
        assertEquals("Encomenda: exige 50% antes da cozinha (RN02)",
                TelaNovoPedido.textoDaRegra(TipoPedido.ENCOMENDA, new BigDecimal("10.00"), TODA_ENCOMENDA_50));
        assertTrue(TelaNovoPedido.textoDaRegra(TipoPedido.ENCOMENDA, new BigDecimal("100.00"), A_PARTIR_DE_500_COM_30_5)
                .startsWith("Encomenda a partir de R$"));
    }

    @Test
    void semAsRegrasDoServidorNaoInventaUmSinal() {
        assertFalse(TelaNovoPedido.exigeSinal(TipoPedido.ENCOMENDA, new BigDecimal("900.00"), null));
        assertEquals(new BigDecimal("0.00"), TelaNovoPedido.sinalMinimo(TipoPedido.ENCOMENDA, new BigDecimal("900.00"), null));
        assertEquals("Regra do sinal ainda não carregada do servidor",
                TelaNovoPedido.textoDaRegra(TipoPedido.ENCOMENDA, new BigDecimal("900.00"), null));
    }

    @Test
    void aoRecarregarOCatalogoOsItensFicamComOPrecoNovoEOsQueSairamSaem() {
        ProdutoDTO bolo = produto(1, "Bolo de pote", "14.00");
        ProdutoDTO torta = produto(2, "Torta de limão", "95.00");
        Map<ProdutoDTO, Integer> escolhidas = new LinkedHashMap<>();
        escolhidas.put(bolo, 6);
        escolhidas.put(torta, 1);
        ProdutoDTO boloMaisCaro = produto(1, "Bolo de pote", "15.00");

        Map<ProdutoDTO, Integer> atualizadas = TelaNovoPedido.manterNoCatalogo(escolhidas,
                List.of(boloMaisCaro, produto(3, "Brigadeiro", "3.00")));

        assertEquals(Map.of(boloMaisCaro, 6), atualizadas);
    }
}

package coreerp.pedido;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** O item do pedido como chega pela rede, com a personalização (RN07). */
class ItemPedidoDTOTest {

    @Test
    void personalizacaoEmTextoJuntaOQueEntraEOQueSai() {
        ItemPedidoDTO item = new ItemPedidoDTO(3, "Torta de Morango", 1, new BigDecimal("101.00"),
                new BigDecimal("101.00"), null, List.of(new PersonalizacaoDTO(true, "Morango", new BigDecimal("6.00")),
                new PersonalizacaoDTO(false, "Ovos", BigDecimal.ZERO)));

        assertEquals("com Morango, sem Ovos", item.personalizacaoEmTexto());
    }

    @Test
    void itemSemPersonalizacaoTemListaVaziaETextoNulo() {
        ItemPedidoDTO item = new ItemPedidoDTO(1, "Bolo", 2, BigDecimal.TEN, new BigDecimal("20"), "sem lactose");

        assertEquals(List.of(), item.personalizacoes());
        assertNull(item.personalizacaoEmTexto());
        assertEquals(List.of(), new NovoItemDTO(1, 2, null).adicionais());
        assertEquals(List.of(), new NovoItemDTO(1, 2, null, null, null).removidos());
    }
}

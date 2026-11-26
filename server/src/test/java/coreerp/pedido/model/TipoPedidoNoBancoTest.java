package coreerp.pedido.model;

import coreerp.pedido.enums.TipoPedido;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TipoPedidoNoBancoTest {

    private final TipoPedidoNoBanco conversor = new TipoPedidoNoBanco();

    @Test
    void balcaoFicaGravadoComoProntaEntregaComoNosDadosDoBanco() {
        assertEquals("PRONTA_ENTREGA", conversor.convertToDatabaseColumn(TipoPedido.BALCAO));
        assertEquals(TipoPedido.BALCAO, conversor.convertToEntityAttribute("PRONTA_ENTREGA"));
    }

    @Test
    void leTambemBalcaoParaOBancoQueJaUsarONomeDoJava() {
        assertEquals(TipoPedido.BALCAO, conversor.convertToEntityAttribute(" BALCAO "));
    }

    @Test
    void encomendaTemOMesmoNomeNoBanco() {
        assertEquals("ENCOMENDA", conversor.convertToDatabaseColumn(TipoPedido.ENCOMENDA));
        assertEquals(TipoPedido.ENCOMENDA, conversor.convertToEntityAttribute("ENCOMENDA"));
    }

    @Test
    void vazioContinuaVazio() {
        assertNull(conversor.convertToDatabaseColumn(null));
        assertNull(conversor.convertToEntityAttribute(null));
    }

    @Test
    void valorDesconhecidoNoBancoDaErroComOValor() {
        IllegalStateException erro = assertThrows(IllegalStateException.class,
                () -> conversor.convertToEntityAttribute("DELIVERY"));

        assertTrue(erro.getMessage().contains("DELIVERY"));
    }
}

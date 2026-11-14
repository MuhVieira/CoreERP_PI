package org.example.pedido.model;
import org.example.pedido.enums.StatusPedido;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

//------------------------------------------

class PedidoTest {

    @Test
    void pedidoNovoAvancaProducao(){
        Pedido pedido = new Pedido();

        pedido.avancarPara(StatusPedido.EM_PRODUCAO);

        assertEquals(StatusPedido.EM_PRODUCAO, pedido.getStatusPedido());
    }
}

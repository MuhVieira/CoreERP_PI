package coreerp.pedido.service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

class PagamentosFalsos implements PagamentosDoPedido {

    private final Map<Integer, BigDecimal> pagos = new HashMap<>();

    void pagar(int idPedido, String valor) {
        pagos.merge(idPedido, new BigDecimal(valor), BigDecimal::add);
    }

    @Override
    public BigDecimal totalPago(int idPedido) {
        return pagos.getOrDefault(idPedido, BigDecimal.ZERO);
    }
}

package coreerp.pedido.service;

import coreerp.pedido.model.Pedido;
import coreerp.producao.model.FaltaInsumo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

class ProducaoFalsa implements ProducaoDoPedido {

    static final BigDecimal VALOR_DA_PERDA = new BigDecimal("12.50");

    final List<Integer> baixados = new ArrayList<>();
    final List<Integer> perdas = new ArrayList<>();
    private final List<FaltaInsumo> faltas = new ArrayList<>();

    void faltarFarinha() {
        faltas.add(new FaltaInsumo(1, "Farinha de trigo", "g", new BigDecimal("2000"), new BigDecimal("1500")));
    }

    @Override
    public List<FaltaInsumo> verificarFaltas(Pedido pedido) {
        return List.copyOf(faltas);
    }

    @Override
    public void baixarEstoque(Pedido pedido) {
        baixados.add(pedido.getIdPedido());
    }

    @Override
    public BigDecimal registrarPerda(int idPedido) {
        perdas.add(idPedido);
        return VALOR_DA_PERDA;
    }
}

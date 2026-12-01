package coreerp.insumo.service;

import coreerp.insumo.model.Insumo;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.model.ItemPedido;
import coreerp.pedido.model.Pedido;
import coreerp.produto.model.ItemReceita;
import coreerp.produto.model.Produto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import coreerp.pedido.enums.TipoPersonalizacao;
import coreerp.pedido.model.Personalizacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ConsumoPrevistoTest {

    private static final LocalDateTime HOJE = LocalDateTime.of(2026, 11, 30, 9, 0);

    private final Insumo farinha = insumo(1, "Farinha");
    private final Insumo ovos = insumo(2, "Ovos");
    private final Produto bolo = new Produto(1, "Bolo", BigDecimal.TEN);

    private static Insumo insumo(int id, String nome) {
        Insumo insumo = new Insumo(nome, "g", BigDecimal.ZERO, BigDecimal.ONE);
        insumo.setIdInsumo(id);
        return insumo;
    }

    private static Pedido pedido(int id, int bolos, LocalDateTime entrega, boolean emProducao) {
        Pedido pedido = new Pedido();
        pedido.setIdPedido(id);
        pedido.setDataHoraEntrega(entrega);
        pedido.adicionarItem(new ItemPedido(1, bolos, BigDecimal.TEN));
        if (emProducao) {
            pedido.avancarPara(StatusPedido.EM_PRODUCAO);
        }
        return pedido;
    }

    @Test
    void somaPelaFichaSoOsPedidosAguardandoComEntregaAteOLimite() {
        bolo.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("500")));
        bolo.adicionarItemReceita(new ItemReceita(ovos, new BigDecimal("4")));
        List<Pedido> pedidos = List.of(pedido(1, 2, HOJE.plusDays(3), false), pedido(2, 1, HOJE.plusDays(1), false),
                pedido(3, 5, HOJE.plusDays(10), false), pedido(4, 9, HOJE.plusDays(2), true));

        Map<Integer, ConsumoPrevisto.Reserva> reservas = ConsumoPrevisto.calcular(pedidos, List.of(bolo), HOJE.plusDays(7));

        assertEquals(0, new BigDecimal("1500").compareTo(reservas.get(1).quantidade()));
        assertEquals(0, new BigDecimal("12").compareTo(reservas.get(2).quantidade()));
        assertEquals(2, reservas.get(1).pedidos());
        assertEquals(HOJE.plusDays(1), reservas.get(1).primeiraEntrega());
    }

    @Test
    void personalizacaoDoItemMudaOConsumoPrevisto() {
        bolo.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("500")));
        bolo.adicionarItemReceita(new ItemReceita(ovos, new BigDecimal("4")));
        Pedido semOvos = pedido(1, 2, HOJE.plusDays(1), false);
        semOvos.getItens().getFirst().adicionarPersonalizacao(new Personalizacao(2, "Ovos", TipoPersonalizacao.REMOVER,
                new BigDecimal("4"), BigDecimal.ZERO));
        semOvos.getItens().getFirst().adicionarPersonalizacao(new Personalizacao(3, "Granulado",
                TipoPersonalizacao.ADICIONAR, new BigDecimal("20"), BigDecimal.ONE));

        Map<Integer, ConsumoPrevisto.Reserva> reservas = ConsumoPrevisto.calcular(List.of(semOvos), List.of(bolo), null);

        assertEquals(0, new BigDecimal("1000").compareTo(reservas.get(1).quantidade()));
        assertFalse(reservas.containsKey(2));
        assertEquals(0, new BigDecimal("40").compareTo(reservas.get(3).quantidade()));
    }

    @Test
    void semLimiteEntramTodosOsPedidosEmAberto() {
        bolo.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("500")));
        List<Pedido> pedidos = List.of(pedido(1, 2, HOJE.plusDays(3), false), pedido(3, 5, HOJE.plusDays(30), false));

        Map<Integer, ConsumoPrevisto.Reserva> reservas = ConsumoPrevisto.calcular(pedidos, List.of(bolo), null);

        assertEquals(0, new BigDecimal("3500").compareTo(reservas.get(1).quantidade()));
        assertFalse(reservas.containsKey(2));
    }
}

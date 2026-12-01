package coreerp.insumo.service;

import coreerp.pedido.StatusPedido;
import coreerp.pedido.model.ItemPedido;
import coreerp.pedido.model.Pedido;
import coreerp.pedido.model.Personalizacao;
import coreerp.producao.model.ItemProducao;
import coreerp.produto.model.Produto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Quanto de cada insumo os pedidos já registrados vão consumir pela ficha técnica. Só entram os
 * pedidos aguardando pagamento: os que já foram para a produção já baixaram o estoque (RN03).
 */
public final class ConsumoPrevisto {

    private ConsumoPrevisto() {
    }

    /**
     * O que os pedidos reservam de um insumo.
     *
     * @param quantidade      a soma das quantidades pela ficha técnica
     * @param pedidos         quantos pedidos usam o insumo
     * @param primeiraEntrega a entrega (ou retirada) mais próxima entre esses pedidos
     */
    public record Reserva(BigDecimal quantidade, int pedidos, LocalDateTime primeiraEntrega) {
    }

    /**
     * Calcula a reserva de cada insumo.
     *
     * @param pedidos  os pedidos do banco
     * @param produtos os produtos com a ficha técnica
     * @param ate      a última entrega que entra, ou {@code null} para todos os pedidos em aberto
     * @return a reserva por identificador do insumo; insumo sem reserva não aparece
     */
    public static Map<Integer, Reserva> calcular(List<Pedido> pedidos, List<Produto> produtos, LocalDateTime ate) {
        Map<Integer, Produto> produtoPorId = new HashMap<>();
        for (Produto produto : produtos) {
            produtoPorId.put(produto.getIdProduto(), produto);
        }
        Map<Integer, BigDecimal> quantidades = new HashMap<>();
        Map<Integer, Set<Integer>> pedidosDoInsumo = new HashMap<>();
        Map<Integer, LocalDateTime> primeira = new HashMap<>();
        for (Pedido pedido : pedidos) {
            if (pedido.getStatusPedido() != StatusPedido.AGUARDANDO_PAGAMENTO) {
                continue;
            }
            LocalDateTime entrega = pedido.getDataHoraEntrega() != null ? pedido.getDataHoraEntrega()
                    : pedido.getDataHoraPedido();
            if (ate != null && entrega != null && entrega.isAfter(ate)) {
                continue;
            }
            for (ItemPedido item : pedido.getItens()) {
                Produto produto = produtoPorId.get(item.getIdProduto());
                if (produto == null) {
                    continue;
                }
                Map<Integer, BigDecimal> consumo = new ItemProducao(produto, item.getQuantidade(),
                        Personalizacao.variacoesPorUnidade(item.getPersonalizacoes())).consumoPorInsumo();
                for (Map.Entry<Integer, BigDecimal> doItem : consumo.entrySet()) {
                    int idInsumo = doItem.getKey();
                    quantidades.merge(idInsumo, doItem.getValue(), BigDecimal::add);
                    pedidosDoInsumo.computeIfAbsent(idInsumo, k -> new HashSet<>()).add(pedido.getIdPedido());
                    if (entrega != null) {
                        primeira.merge(idInsumo, entrega, (a, b) -> a.isBefore(b) ? a : b);
                    }
                }
            }
        }
        Map<Integer, Reserva> reservas = new HashMap<>();
        for (Map.Entry<Integer, BigDecimal> e : quantidades.entrySet()) {
            reservas.put(e.getKey(), new Reserva(e.getValue(), pedidosDoInsumo.get(e.getKey()).size(),
                    primeira.get(e.getKey())));
        }
        return reservas;
    }
}

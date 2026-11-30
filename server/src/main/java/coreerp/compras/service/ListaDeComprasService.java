package coreerp.compras.service;

import coreerp.compras.ItemDeCompraDTO;
import coreerp.compras.ListaDeComprasDTO;
import coreerp.insumo.model.Insumo;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.model.ItemPedido;
import coreerp.pedido.model.Pedido;
import coreerp.produto.model.ItemReceita;
import coreerp.produto.model.Produto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Calcula a lista de compras (RF13) pelos pedidos em aberto, pelas fichas técnicas e pelo estoque.
 *
 * <p>Entram na conta os pedidos que ainda não baixaram o estoque: os "Aguardando pagamento", porque
 * a baixa só acontece na entrada em produção (RN03). Para cada insumo:</p>
 * <pre>
 *   reservado      = soma, nos pedidos em aberto, da quantidade do item × a quantidade da ficha
 *   saldo previsto = saldo de hoje − reservado
 *   comprar        = estoque mínimo − saldo previsto (quando for maior que zero)
 *   ruptura        = saldo previsto negativo
 * </pre>
 * <p>Só aparecem os insumos com algo a comprar. Falta a data-limite do RF13: o banco não tem a data
 * de entrega do pedido nem o prazo de reposição do fornecedor.</p>
 */
public class ListaDeComprasService {

    private final Supplier<List<Pedido>> pedidos;
    private final Supplier<List<Produto>> produtos;
    private final Supplier<List<Insumo>> insumos;
    private final Clock relogio;

    /**
     * Cria o service com as fontes dos dados.
     *
     * @param pedidos  todos os pedidos gravados
     * @param produtos os produtos, com a ficha técnica
     * @param insumos  os insumos, com o saldo e o estoque mínimo
     * @param relogio  de onde vem a hora do cálculo
     */
    public ListaDeComprasService(Supplier<List<Pedido>> pedidos, Supplier<List<Produto>> produtos,
                                 Supplier<List<Insumo>> insumos, Clock relogio) {
        this.pedidos = pedidos;
        this.produtos = produtos;
        this.insumos = insumos;
        this.relogio = relogio;
    }

    /**
     * Calcula a lista de compras de agora.
     *
     * @return os insumos a comprar, primeiro os em ruptura e depois pelo nome
     */
    public ListaDeComprasDTO calcular() {
        Map<Integer, Produto> produtoPorId = new HashMap<>();
        for (Produto produto : produtos.get()) {
            produtoPorId.put(produto.getIdProduto(), produto);
        }
        Map<Integer, BigDecimal> reservado = new HashMap<>();
        int emAberto = 0;
        for (Pedido pedido : pedidos.get()) {
            if (pedido.getStatusPedido() != StatusPedido.AGUARDANDO_PAGAMENTO) {
                continue;
            }
            emAberto++;
            for (ItemPedido item : pedido.getItens()) {
                Produto produto = produtoPorId.get(item.getIdProduto());
                if (produto == null) {
                    continue;
                }
                for (ItemReceita receita : produto.getItensReceita()) {
                    BigDecimal quantidade = receita.getQuantidadeUtilizada().multiply(BigDecimal.valueOf(item.getQuantidade()));
                    reservado.merge(receita.getInsumo().getIdInsumo(), quantidade, BigDecimal::add);
                }
            }
        }
        List<ItemDeCompraDTO> itens = new ArrayList<>();
        for (Insumo insumo : insumos.get()) {
            BigDecimal saldo = insumo.getQuantidadeEstoque();
            BigDecimal usado = reservado.getOrDefault(insumo.getIdInsumo(), BigDecimal.ZERO);
            BigDecimal previsto = saldo.subtract(usado);
            BigDecimal comprar = insumo.getEstoqueMinimo().subtract(previsto);
            if (comprar.signum() > 0) {
                itens.add(new ItemDeCompraDTO(insumo.getIdInsumo(), insumo.getNome(), insumo.getUnidadeMedida(),
                        quantidade(saldo), quantidade(insumo.getEstoqueMinimo()), quantidade(usado), quantidade(previsto),
                        quantidade(comprar), previsto.signum() < 0));
            }
        }
        itens.sort(Comparator.comparing(ItemDeCompraDTO::ruptura).reversed().thenComparing(ItemDeCompraDTO::nome));
        return new ListaDeComprasDTO(LocalDateTime.now(relogio), emAberto, itens);
    }

    private static BigDecimal quantidade(BigDecimal valor) {
        return valor.setScale(3, RoundingMode.HALF_UP);
    }
}

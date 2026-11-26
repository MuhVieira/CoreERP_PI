package coreerp.producao.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.insumo.enums.MotivoMovimentacao;
import coreerp.insumo.model.Insumo;
import coreerp.insumo.model.MovimentacaoEstoque;
import coreerp.insumo.service.EstoqueInsumoService;
import coreerp.producao.model.FaltaInsumo;
import coreerp.producao.model.ItemProducao;
import coreerp.produto.model.ItemReceita;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Baixa do estoque de insumos pela ficha técnica dos produtos de um pedido
 * (UC18 Baixar estoque pela ficha técnica e UC19 Alertar estoque insuficiente).
 *
 * Fluxo esperado quando o pedido vai entrar em "Em Produção" (RN03):
 *   chamar {@link #verificarFaltas(List)};
 *   se a lista vier com itens, mostrar o alerta e pedir confirmação (RN10);
 *   com a lista vazia ou com a confirmação, chamar {@link #baixarEstoque(int, List)}.
 * Se o pedido for cancelado depois disso, chamar
 * {@link #registrarPerdaPorCancelamento(int)} (RN08).
 */
public class BaixaEstoqueService {

    private final EstoqueInsumoService estoque;

    /**
     * Cria o service usando o estoque de insumos informado.
     *
     * @param estoque o serviço de estoque de insumos
     */
    public BaixaEstoqueService(EstoqueInsumoService estoque) {
        this.estoque = estoque;
    }

    /**
     * Calcula quanto de cada insumo os itens consomem: para cada item, a
     * quantidade da ficha técnica vezes a quantidade do produto, somando os
     * insumos que aparecem em mais de um produto.
     *
     * @param itens os produtos e as quantidades a produzir
     * @return a quantidade de cada insumo, pelo identificador do insumo
     * @throws RegraDeNegocioException se algum item não tiver produto ou tiver quantidade menor que 1
     */
    public Map<Integer, BigDecimal> calcularConsumo(List<ItemProducao> itens) {
        Map<Integer, BigDecimal> consumo = new LinkedHashMap<>();
        for (ItemProducao item : itens) {
            if (item.produto() == null) {
                throw new RegraDeNegocioException("Todo item de produção precisa de um produto.");
            }
            if (item.quantidade() < 1) {
                throw new RegraDeNegocioException("A quantidade de \"" + item.produto().getNome() + "\" deve ser pelo menos 1.");
            }
            BigDecimal quantidadeProduto = BigDecimal.valueOf(item.quantidade());
            for (ItemReceita itemReceita : item.produto().getItensReceita()) {
                BigDecimal necessario = itemReceita.getQuantidadeUtilizada().multiply(quantidadeProduto);
                consumo.merge(itemReceita.getInsumo().getIdInsumo(), necessario, BigDecimal::add);
            }
        }
        return consumo;
    }

    /**
     * Lista os insumos sem estoque suficiente para produzir os itens (UC19, RN10).
     * Não altera o estoque.
     *
     * @param itens os produtos e as quantidades a produzir
     * @return os insumos que faltam; lista vazia se o estoque for suficiente
     * @throws RegraDeNegocioException se um item for inválido ou um insumo da ficha técnica não existir no estoque
     */
    public List<FaltaInsumo> verificarFaltas(List<ItemProducao> itens) {
        List<FaltaInsumo> faltas = new ArrayList<>();
        for (Map.Entry<Integer, BigDecimal> entrada : calcularConsumo(itens).entrySet()) {
            Insumo insumo = buscarInsumoObrigatorio(entrada.getKey());
            BigDecimal necessario = entrada.getValue();
            if (necessario.compareTo(insumo.getQuantidadeEstoque()) > 0) {
                faltas.add(new FaltaInsumo(insumo.getIdInsumo(), insumo.getNome(), insumo.getUnidadeMedida(),
                        necessario, insumo.getQuantidadeEstoque()));
            }
        }
        return faltas;
    }

    /**
     * Desconta do estoque os insumos usados para produzir os itens de um pedido
     * (UC18, RN03). Não bloqueia por falta de estoque: a confirmação da RN10 é
     * feita antes, com {@link #verificarFaltas(List)}.
     *
     * @param idPedido o pedido que está entrando em produção
     * @param itens    os produtos e as quantidades do pedido
     * @throws RegraDeNegocioException se um item for inválido ou um insumo da ficha técnica não existir no estoque, ou se o pedido já tiver baixa de estoque (de produção ou de perda)
     */
    public void baixarEstoque(int idPedido, List<ItemProducao> itens) {
        if (!estoque.listarSaidasDoPedido(idPedido).isEmpty()) {
            throw new RegraDeNegocioException("O estoque do pedido " + idPedido + " já foi baixado.");
        }
        Map<Integer, BigDecimal> consumo = calcularConsumo(itens);
        for (Integer idInsumo : consumo.keySet()) {
            buscarInsumoObrigatorio(idInsumo);
        }
        for (Map.Entry<Integer, BigDecimal> entrada : consumo.entrySet()) {
            estoque.registrarSaida(entrada.getKey(), entrada.getValue(), MotivoMovimentacao.PRODUCAO, idPedido);
        }
    }

    /**
     * Registra como perda os insumos já baixados de um pedido cancelado depois
     * de entrar em produção (RN08). O estoque não volta, porque os insumos já
     * foram usados.
     *
     * @param idPedido o pedido cancelado
     * @return o valor perdido: a soma da quantidade de cada insumo vezes o custo unitário atual
     * @throws RegraDeNegocioException se o pedido não tiver baixa de produção a registrar como perda
     */
    public BigDecimal registrarPerdaPorCancelamento(int idPedido) {
        List<MovimentacaoEstoque> saidas = saidasDeProducao(idPedido);
        if (saidas.isEmpty()) {
            throw new RegraDeNegocioException("O pedido " + idPedido + " não tem baixa de produção para registrar como perda.");
        }
        BigDecimal valorPerdido = BigDecimal.ZERO;
        for (MovimentacaoEstoque saida : saidas) {
            Insumo insumo = buscarInsumoObrigatorio(saida.getIdInsumo());
            valorPerdido = valorPerdido.add(saida.getQuantidade().multiply(insumo.getCustoUnitario()));
        }
        estoque.reclassificarComoPerda(idPedido);
        return valorPerdido;
    }

    /**
     * Lista as saídas de produção (sem as de perda) já registradas para um pedido.
     *
     * @param idPedido o identificador do pedido
     * @return as saídas com motivo {@link MotivoMovimentacao#PRODUCAO}
     */
    private List<MovimentacaoEstoque> saidasDeProducao(int idPedido) {
        List<MovimentacaoEstoque> deProducao = new ArrayList<>();
        for (MovimentacaoEstoque saida : estoque.listarSaidasDoPedido(idPedido)) {
            if (saida.getMotivoMovimentacao() == MotivoMovimentacao.PRODUCAO) {
                deProducao.add(saida);
            }
        }
        return deProducao;
    }

    /**
     * Busca um insumo no estoque e dá erro se ele não existir.
     *
     * @param idInsumo o identificador do insumo
     * @return o insumo encontrado
     * @throws RegraDeNegocioException se o insumo não existir no estoque
     */
    private Insumo buscarInsumoObrigatorio(int idInsumo) {
        Insumo insumo = estoque.buscarInsumo(idInsumo);
        if (insumo == null) {
            throw new RegraDeNegocioException("O insumo com ID " + idInsumo + " da ficha técnica não existe no estoque.");
        }
        return insumo;
    }
}

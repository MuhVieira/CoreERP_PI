package coreerp.pedido.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.pedido.model.ItemPedido;
import coreerp.pedido.model.Pedido;
import coreerp.pedido.model.Personalizacao;
import coreerp.producao.model.FaltaInsumo;
import coreerp.producao.model.ItemProducao;
import coreerp.producao.service.BaixaEstoqueService;
import coreerp.produto.dao.ProdutoDAO;
import coreerp.produto.model.Produto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Liga o {@link PedidoService} ao estoque de insumos (M03): cada item do pedido vira um
 * {@link ItemProducao} com o produto cadastrado, e o {@link BaixaEstoqueService} calcula o
 * consumo pela ficha técnica.
 *
 * <p>O pedido guarda só o identificador do produto. Por isso o produto, com a ficha técnica, é
 * buscado no {@link ProdutoDAO} a cada operação. As personalizações do item (RN07) ainda não
 * mudam o consumo de insumos.</p>
 */
public class ProducaoPelaFichaTecnica implements ProducaoDoPedido {

    private final ProdutoDAO produtos;
    private final BaixaEstoqueService baixaEstoque;

    /**
     * Cria a produção do pedido sobre os produtos cadastrados e a baixa de estoque.
     *
     * @param produtos     onde buscar o produto de cada item, com a ficha técnica
     * @param baixaEstoque o service que calcula o consumo e movimenta o estoque de insumos
     */
    public ProducaoPelaFichaTecnica(ProdutoDAO produtos, BaixaEstoqueService baixaEstoque) {
        this.produtos = produtos;
        this.baixaEstoque = baixaEstoque;
    }

    /**
     * {@inheritDoc}
     *
     * @throws RegraDeNegocioException se algum item tiver um produto que não está cadastrado ou
     *         se um insumo da ficha técnica não existir no estoque
     */
    @Override
    public List<FaltaInsumo> verificarFaltas(Pedido pedido) {
        return baixaEstoque.verificarFaltas(itensDeProducao(pedido));
    }

    /**
     * {@inheritDoc}
     *
     * @throws RegraDeNegocioException se algum item tiver um produto que não está cadastrado, se
     *         um insumo da ficha técnica não existir no estoque ou se o pedido já tiver baixa
     */
    @Override
    public void baixarEstoque(Pedido pedido) {
        baixaEstoque.baixarEstoque(pedido.getIdPedido(), itensDeProducao(pedido));
    }

    /**
     * {@inheritDoc}
     *
     * @throws RegraDeNegocioException se o pedido não tiver baixa de produção a registrar como perda
     */
    @Override
    public BigDecimal registrarPerda(int idPedido) {
        return baixaEstoque.registrarPerdaPorCancelamento(idPedido);
    }

    /**
     * Converte os itens do pedido no formato da produção, com o produto cadastrado de cada um.
     *
     * @param pedido o pedido a converter
     * @return um item de produção por item do pedido, na mesma ordem
     * @throws RegraDeNegocioException se algum item tiver um produto que não está cadastrado
     */
    private List<ItemProducao> itensDeProducao(Pedido pedido) {
        List<ItemProducao> itens = new ArrayList<>();
        for (ItemPedido item : pedido.getItens()) {
            Produto produto = produtos.buscarPorId(item.getIdProduto());
            if (produto == null) {
                throw new RegraDeNegocioException("O produto com ID " + item.getIdProduto() + " do pedido #"
                        + pedido.getIdPedido() + " não está cadastrado.");
            }
            itens.add(new ItemProducao(produto, item.getQuantidade(),
                    Personalizacao.variacoesPorUnidade(item.getPersonalizacoes())));
        }
        return itens;
    }
}

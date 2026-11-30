package coreerp.produto.remoto;

import coreerp.comum.RegraDeNegocioException;
import coreerp.produto.ItemDaFichaDTO;
import coreerp.produto.ProdutoDTO;
import coreerp.produto.ProdutoRemoto;
import coreerp.produto.model.Produto;
import coreerp.produto.service.ProdutoService;

import java.math.RoundingMode;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Os produtos que as estações leem pela rede (implementa o {@link ProdutoRemoto} do
 * {@code shared}).
 *
 * <p>Não tem regra de negócio: lê os produtos pelo {@link ProdutoService} e devolve cada um como
 * {@link ProdutoDTO}, com o custo calculado pela ficha técnica.</p>
 */
public class ProdutoRemotoImpl implements ProdutoRemoto {

    private static final Comparator<Object> ALFABETICA = Collator.getInstance(Locale.of("pt", "BR"));

    private final ProdutoService produtos;

    /**
     * Cria a implementação com o service do M03.
     *
     * @param produtos as regras dos produtos
     */
    public ProdutoRemotoImpl(ProdutoService produtos) {
        this.produtos = produtos;
    }

    @Override
    public List<ProdutoDTO> listarProdutos() {
        return produtos.listarTodos().stream()
                .map(ProdutoRemotoImpl::paraDTO)
                .sorted(Comparator.comparing(ProdutoDTO::nome, ALFABETICA).thenComparingInt(ProdutoDTO::id))
                .toList();
    }

    @Override
    public List<ItemDaFichaDTO> fichaTecnica(int idProduto) {
        Produto produto = produtos.buscarPorId(idProduto);
        if (produto == null) {
            throw new RegraDeNegocioException("O produto #" + idProduto + " não foi encontrado.");
        }
        return produto.getItensReceita().stream()
                .map(i -> new ItemDaFichaDTO(i.getInsumo().getNome(), i.getInsumo().getUnidadeMedida(),
                        i.getQuantidadeUtilizada(), i.getInsumo().getCustoUnitario(),
                        i.calcularCusto().setScale(2, RoundingMode.HALF_UP)))
                .sorted(Comparator.comparing(ItemDaFichaDTO::custo).reversed().thenComparing(ItemDaFichaDTO::insumo))
                .toList();
    }

    /**
     * Converte o produto para o formato da rede.
     *
     * @param produto o produto lido do banco, com a ficha técnica
     * @return o produto com o custo pela ficha arredondado para 2 casas
     */
    static ProdutoDTO paraDTO(Produto produto) {
        return new ProdutoDTO(produto.getIdProduto(), produto.getNome(), produto.getPrecoUnitario(),
                produto.calcularCusto().setScale(2, RoundingMode.HALF_UP), produto.getItensReceita().size());
    }
}

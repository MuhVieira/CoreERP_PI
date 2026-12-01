package coreerp.produto.remoto;

import coreerp.comum.RegraDeNegocioException;
import coreerp.insumo.model.Insumo;
import coreerp.pedido.model.Pedido;
import coreerp.produto.AdicionalDTO;
import coreerp.produto.ItemDaFichaDTO;
import coreerp.produto.ItemDaReceitaDTO;
import coreerp.produto.NovoProdutoDTO;
import coreerp.produto.ProdutoDTO;
import coreerp.produto.ProdutoRemoto;
import coreerp.produto.dao.AdicionalDAO;
import coreerp.produto.dao.AdicionalEmMemoriaDAO;
import coreerp.produto.model.Adicional;
import coreerp.produto.model.ItemReceita;
import coreerp.produto.model.Produto;
import coreerp.produto.service.ProdutoService;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.service.ConferenciaDePapel;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Collator;
import java.text.NumberFormat;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/**
 * Os produtos que as estações leem pela rede (implementa o {@link ProdutoRemoto} do
 * {@code shared}).
 *
 * <p>Lê os produtos pelo {@link ProdutoService} e devolve cada um como {@link ProdutoDTO}, com o
 * custo calculado pela ficha técnica. O cadastro e a alteração conferem no servidor se quem faz é
 * Administrativo ou Super Admin, montam a ficha com os insumos do banco, passam pelas regras do
 * {@link ProdutoService} e vão para o log de auditoria (RF18). A exclusão também é só da gestão, e
 * só sai o produto que nenhum pedido tem, cancelado ou não.</p>
 *
 * <p>O cardápio de adicionais (RN07) também passa por aqui: qualquer papel lê, e só a gestão
 * inclui, altera ou tira um insumo dele, com o log de auditoria.</p>
 */
public class ProdutoRemotoImpl implements ProdutoRemoto {

    private static final Comparator<Object> ALFABETICA = Collator.getInstance(Locale.of("pt", "BR"));
    private static final int TAMANHO_DO_NOME = 120;
    private static final String TABELA = "produto";

    private final ProdutoService produtos;
    private final IntFunction<Insumo> insumos;
    private final ConferenciaDePapel papeis;
    private final BiConsumer<Integer, String> auditoria;
    private final Supplier<List<Pedido>> pedidos;
    private final AdicionalDAO adicionais;

    /**
     * Cria a implementação com o service do M03 e o cardápio de adicionais vazio, em memória.
     *
     * @param produtos  as regras dos produtos
     * @param insumos   busca o insumo pelo identificador, ou {@code null} se não existir
     * @param papeis    confere o papel de quem cadastra, altera ou exclui
     * @param auditoria grava no log quem fez (identificador do funcionário) e o que fez
     * @param pedidos   os pedidos gravados, para saber se o produto já foi vendido
     */
    public ProdutoRemotoImpl(ProdutoService produtos, IntFunction<Insumo> insumos, ConferenciaDePapel papeis,
                             BiConsumer<Integer, String> auditoria, Supplier<List<Pedido>> pedidos) {
        this(produtos, insumos, papeis, auditoria, pedidos, new AdicionalEmMemoriaDAO());
    }

    /**
     * Cria a implementação com o service do M03 e o cardápio de adicionais (RN07).
     *
     * @param produtos   as regras dos produtos
     * @param insumos    busca o insumo pelo identificador, ou {@code null} se não existir
     * @param papeis     confere o papel de quem cadastra, altera ou exclui
     * @param auditoria  grava no log quem fez (identificador do funcionário) e o que fez
     * @param pedidos    os pedidos gravados, para saber se o produto já foi vendido
     * @param adicionais onde fica o cardápio de adicionais
     */
    public ProdutoRemotoImpl(ProdutoService produtos, IntFunction<Insumo> insumos, ConferenciaDePapel papeis,
                             BiConsumer<Integer, String> auditoria, Supplier<List<Pedido>> pedidos,
                             AdicionalDAO adicionais) {
        this.produtos = produtos;
        this.insumos = insumos;
        this.papeis = papeis;
        this.auditoria = auditoria;
        this.pedidos = pedidos;
        this.adicionais = adicionais;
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
                .map(i -> new ItemDaFichaDTO(i.getInsumo().getIdInsumo(), i.getInsumo().getNome(), i.getInsumo().getUnidadeMedida(),
                        i.getQuantidadeUtilizada(), i.getInsumo().getCustoUnitario(),
                        i.calcularCusto().setScale(2, RoundingMode.HALF_UP)))
                .sorted(Comparator.comparing(ItemDaFichaDTO::custo).reversed().thenComparing(ItemDaFichaDTO::insumo))
                .toList();
    }

    @Override
    public ProdutoDTO cadastrarProduto(long idQuemFaz, NovoProdutoDTO novo) {
        Funcionario quem = papeis.gestao(idQuemFaz, "cadastrar produtos");
        Produto produto = montar(0, novo);
        produtos.salvar(produto);
        auditoria.accept(quem.getIdFuncionario(), "Cadastrou o produto " + produto.getNome() + " por "
                + moeda(produto.getPrecoUnitario()) + " com " + textoDaFicha(produto));
        return paraDTO(produto);
    }

    @Override
    public ProdutoDTO atualizarProduto(long idQuemFaz, int idProduto, NovoProdutoDTO dados) {
        Funcionario quem = papeis.gestao(idQuemFaz, "alterar produtos");
        Produto antes = produtos.buscarPorId(idProduto);
        if (antes == null) {
            throw new RegraDeNegocioException("O produto #" + idProduto + " não foi encontrado.");
        }
        Produto produto = montar(idProduto, dados);
        produtos.atualizar(produto);
        String preco = antes.getPrecoUnitario().compareTo(produto.getPrecoUnitario()) == 0
                ? moeda(produto.getPrecoUnitario())
                : moeda(antes.getPrecoUnitario()) + " → " + moeda(produto.getPrecoUnitario());
        auditoria.accept(quem.getIdFuncionario(), "Alterou o produto " + antes.getNome()
                + (antes.getNome().equals(produto.getNome()) ? "" : " (agora " + produto.getNome() + ")")
                + ": preço " + preco + ", " + textoDaFicha(produto));
        return paraDTO(produtos.buscarPorId(idProduto));
    }

    @Override
    public void excluirProduto(long idQuemFaz, int idProduto) {
        Funcionario quem = papeis.gestao(idQuemFaz, "excluir produtos");
        Produto produto = produtos.buscarPorId(idProduto);
        if (produto == null) {
            throw new RegraDeNegocioException("O produto #" + idProduto + " não foi encontrado.");
        }
        long vendidos = pedidos.get().stream()
                .filter(p -> p.getItens().stream().anyMatch(i -> i.getIdProduto() == idProduto))
                .count();
        if (vendidos > 0) {
            throw new RegraDeNegocioException(produto.getNome() + " aparece em " + vendidos
                    + (vendidos == 1 ? " pedido" : " pedidos") + " e não pode ser excluído: o pedido guarda o "
                    + "produto vendido e o preço da época (RN14).");
        }
        produtos.deletar(idProduto);
        auditoria.accept(quem.getIdFuncionario(), "Excluiu o produto " + produto.getNome() + " (sem pedidos), com "
                + textoDaFicha(produto));
    }

    @Override
    public List<AdicionalDTO> listarAdicionais() {
        return adicionais.listarTodos().stream()
                .map(ProdutoRemotoImpl::paraDTO)
                .sorted(Comparator.comparing(AdicionalDTO::insumo, ALFABETICA).thenComparingInt(AdicionalDTO::id))
                .toList();
    }

    @Override
    public AdicionalDTO salvarAdicional(long idQuemFaz, int idInsumo, BigDecimal quantidade, BigDecimal preco) {
        Funcionario quem = papeis.gestao(idQuemFaz, "alterar o cardápio de adicionais");
        Insumo insumo = insumos.apply(idInsumo);
        if (insumo == null) {
            throw new RegraDeNegocioException("O insumo #" + idInsumo + " não foi encontrado.");
        }
        if (quantidade == null || quantidade.signum() <= 0) {
            throw new RegraDeNegocioException("A porção do adicional precisa ser maior que zero.");
        }
        if (quantidade.stripTrailingZeros().scale() > 3) {
            throw new RegraDeNegocioException("A porção deve ter no máximo 3 casas depois da vírgula.");
        }
        if (preco == null || preco.signum() < 0) {
            throw new RegraDeNegocioException("O preço do adicional precisa ser zero ou mais.");
        }
        if (preco.stripTrailingZeros().scale() > 2) {
            throw new RegraDeNegocioException("O preço deve ter no máximo 2 casas depois da vírgula.");
        }
        BigDecimal porcao = quantidade.setScale(3, RoundingMode.HALF_UP);
        BigDecimal valor = preco.setScale(2, RoundingMode.HALF_UP);
        Adicional adicional = adicionais.buscarPorInsumo(idInsumo);
        String acao;
        if (adicional == null) {
            adicional = new Adicional(insumo, porcao, valor);
            acao = "Incluiu " + insumo.getNome() + " no cardápio de adicionais: ";
        } else {
            acao = "Alterou o adicional " + insumo.getNome() + " (antes " + textoDoAdicional(adicional) + "): ";
            adicional.setQuantidade(porcao);
            adicional.setPreco(valor);
        }
        adicionais.salvar(adicional);
        auditoria.accept(quem.getIdFuncionario(), acao + textoDoAdicional(adicional));
        return paraDTO(adicional);
    }

    @Override
    public void excluirAdicional(long idQuemFaz, int idAdicional) {
        Funcionario quem = papeis.gestao(idQuemFaz, "alterar o cardápio de adicionais");
        Adicional adicional = adicionais.buscarPorId(idAdicional);
        if (adicional == null) {
            throw new RegraDeNegocioException("O adicional #" + idAdicional + " não foi encontrado.");
        }
        adicionais.deletar(idAdicional);
        auditoria.accept(quem.getIdFuncionario(), "Tirou " + adicional.getInsumo().getNome()
                + " do cardápio de adicionais (" + textoDoAdicional(adicional) + ")");
    }

    private static String textoDoAdicional(Adicional adicional) {
        return adicional.getQuantidade().stripTrailingZeros().toPlainString().replace('.', ',') + " "
                + adicional.getInsumo().getUnidadeMedida() + " por " + moeda(adicional.getPreco());
    }

    /**
     * Converte o adicional para o formato da rede.
     *
     * @param adicional o adicional lido do banco, com o insumo
     * @return o adicional com o nome e a unidade do insumo
     */
    static AdicionalDTO paraDTO(Adicional adicional) {
        Insumo insumo = adicional.getInsumo();
        return new AdicionalDTO(adicional.getIdAdicional(), insumo.getIdInsumo(), insumo.getNome(),
                insumo.getUnidadeMedida(), adicional.getQuantidade(), adicional.getPreco());
    }

    /**
     * Monta o produto com a ficha a partir do que veio da tela, com os insumos do banco.
     *
     * @param idProduto o identificador, ou {@code 0} para um produto novo
     * @param dados     o que veio da tela
     * @return o produto, ainda sem gravar
     * @throws RegraDeNegocioException se faltar os dados, se o nome for longo demais, se o preço tiver
     *                                 mais de 2 casas ou se um insumo da ficha não existir
     */
    private Produto montar(int idProduto, NovoProdutoDTO dados) {
        if (dados == null) {
            throw new RegraDeNegocioException("Os dados do produto não foram informados.");
        }
        String nome = dados.nome() == null ? null : dados.nome().trim();
        if (nome != null && nome.length() > TAMANHO_DO_NOME) {
            throw new RegraDeNegocioException("O nome do produto pode ter no máximo " + TAMANHO_DO_NOME + " caracteres.");
        }
        BigDecimal preco = dados.precoUnitario();
        if (preco != null && preco.stripTrailingZeros().scale() > 2) {
            throw new RegraDeNegocioException("O preço deve ter no máximo 2 casas depois da vírgula.");
        }
        Produto produto = new Produto(idProduto, nome, preco == null ? null : preco.setScale(2, RoundingMode.HALF_UP));
        for (ItemDaReceitaDTO item : dados.ficha()) {
            Insumo insumo = insumos.apply(item.idInsumo());
            if (insumo == null) {
                throw new RegraDeNegocioException("O insumo #" + item.idInsumo() + " da ficha não foi encontrado.");
            }
            BigDecimal quantidade = item.quantidade() == null ? null
                    : item.quantidade().setScale(3, RoundingMode.HALF_UP);
            produto.adicionarItemReceita(new ItemReceita(insumo, quantidade));
        }
        return produto;
    }

    private static String textoDaFicha(Produto produto) {
        int itens = produto.getItensReceita().size();
        return itens == 0 ? "sem ficha técnica" : itens + (itens == 1 ? " insumo" : " insumos") + " na ficha";
    }

    private static String moeda(BigDecimal valor) {
        return NumberFormat.getCurrencyInstance(Locale.of("pt", "BR")).format(valor).replace('\u00a0', ' ');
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

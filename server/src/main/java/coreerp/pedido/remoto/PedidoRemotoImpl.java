package coreerp.pedido.remoto;

import coreerp.cliente.dao.ClienteDAO;
import coreerp.cliente.model.Cliente;
import coreerp.cliente.model.Endereco;
import coreerp.comum.RegraDeNegocioException;
import coreerp.pedido.FaltaInsumoDTO;
import coreerp.pedido.FormaEntrega;
import coreerp.pedido.ItemPedidoDTO;
import coreerp.pedido.NovoItemDTO;
import coreerp.pedido.NovoPedidoDTO;
import coreerp.pedido.PedidoDTO;
import coreerp.pedido.PedidoRemoto;
import coreerp.pedido.PersonalizacaoDTO;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.model.ItemPedido;
import coreerp.pedido.enums.TipoPersonalizacao;
import coreerp.pedido.model.Pedido;
import coreerp.pedido.model.Personalizacao;
import coreerp.pedido.service.PagamentosDoPedido;
import coreerp.pedido.service.PedidoService;
import coreerp.producao.model.FaltaInsumo;
import coreerp.insumo.model.Insumo;
import coreerp.produto.dao.AdicionalDAO;
import coreerp.produto.dao.AdicionalEmMemoriaDAO;
import coreerp.produto.dao.ProdutoDAO;
import coreerp.produto.model.Adicional;
import coreerp.produto.model.ItemReceita;
import coreerp.produto.model.Produto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

/**
 * Os pedidos que as telas de pedidos e a Cozinha chamam pela rede (implementa o
 * {@link PedidoRemoto} do {@code shared}).
 *
 * <p>Não tem regra de negócio: monta o {@link Pedido} a partir do {@link NovoPedidoDTO}, com o
 * cliente do M04, o preço do produto cadastrado (M03) e a personalização de cada item pelo
 * cardápio de adicionais e pela ficha técnica (RN07), passa a chamada para o
 * {@link PedidoService} e devolve o pedido como {@link PedidoDTO}, com o nome dos produtos, o total
 * pago (M06) e o sinal mínimo atual.</p>
 */
public class PedidoRemotoImpl implements PedidoRemoto {

    private final PedidoService pedidos;
    private final PagamentosDoPedido pagamentos;
    private final ClienteDAO clientes;
    private final ProdutoDAO produtos;
    private final AdicionalDAO adicionais;
    private final IntFunction<Insumo> insumos;

    /**
     * Cria a implementação sobre o service de pedidos e os cadastros que ele usa.
     *
     * @param pedidos    as regras do pedido (M05)
     * @param pagamentos o total pago de cada pedido (M06)
     * @param clientes   de onde vem o cliente e os endereços dele (M04)
     * @param produtos   de onde vem o nome e o preço de cada produto (M03)
     */
    public PedidoRemotoImpl(PedidoService pedidos, PagamentosDoPedido pagamentos, ClienteDAO clientes,
                            ProdutoDAO produtos) {
        this(pedidos, pagamentos, clientes, produtos, new AdicionalEmMemoriaDAO(), id -> null);
    }

    /**
     * Cria a implementação com o cardápio de adicionais e os insumos, para a personalização dos
     * itens (RN07).
     *
     * @param pedidos    as regras do pedido (M05)
     * @param pagamentos o total pago de cada pedido (M06)
     * @param clientes   de onde vem o cliente e os endereços dele (M04)
     * @param produtos   de onde vem o nome, o preço e a ficha técnica de cada produto (M03)
     * @param adicionais o cardápio de adicionais, com a porção e o preço de cada um
     * @param insumos    busca o insumo pelo identificador, para o nome na personalização, ou
     *                   devolve {@code null} se não existir
     */
    public PedidoRemotoImpl(PedidoService pedidos, PagamentosDoPedido pagamentos, ClienteDAO clientes,
                            ProdutoDAO produtos, AdicionalDAO adicionais, IntFunction<Insumo> insumos) {
        this.pedidos = pedidos;
        this.pagamentos = pagamentos;
        this.clientes = clientes;
        this.produtos = produtos;
        this.adicionais = adicionais;
        this.insumos = insumos;
    }

    @Override
    public List<PedidoDTO> listarPedidos() {
        return paraDTOs(pedidos.listarTodos());
    }

    @Override
    public List<PedidoDTO> listarPorStatus(StatusPedido status) {
        if (status == null) {
            throw new RegraDeNegocioException("Informe o status dos pedidos.");
        }
        return paraDTOs(pedidos.listarPorStatus(status));
    }

    @Override
    public PedidoDTO buscar(int idPedido) {
        return paraDTO(pedidos.buscar(idPedido), nomesDosProdutos(), new HashMap<>());
    }

    @Override
    public PedidoDTO registrar(NovoPedidoDTO novo) {
        return paraDTO(pedidos.registrar(montar(novo)), nomesDosProdutos(), new HashMap<>());
    }

    @Override
    public List<FaltaInsumoDTO> verificarFaltas(int idPedido) {
        return pedidos.verificarFaltas(idPedido).stream()
                .map(PedidoRemotoImpl::paraDTO)
                .toList();
    }

    @Override
    public void liberarParaProducao(int idPedido, long idQuemFaz, boolean confirmouFaltaDeEstoque) {
        pedidos.liberarParaProducao(idPedido, paraId(idQuemFaz), confirmouFaltaDeEstoque);
    }

    @Override
    public void marcarComoPronto(int idPedido, long idQuemFaz) {
        pedidos.marcarComoPronto(idPedido, paraId(idQuemFaz));
    }

    @Override
    public void sairParaEntrega(int idPedido, long idQuemFaz) {
        pedidos.sairParaEntrega(idPedido, paraId(idQuemFaz));
    }

    @Override
    public void concluir(int idPedido, long idQuemFaz) {
        pedidos.concluir(idPedido, paraId(idQuemFaz));
    }

    /**
     * {@inheritDoc}
     *
     * <p>O identificador chega como {@code long} (o tipo do {@code UsuarioDTO}) e no banco é
     * {@code INTEGER}; um número fora do {@code int} é tratado como usuário que não existe.</p>
     */
    @Override
    public void concluirComExcecao(int idPedido, long idQuemAutoriza, String justificativa) {
        pedidos.concluirComExcecao(idPedido, paraId(idQuemAutoriza), justificativa);
    }

    @Override
    public BigDecimal cancelar(int idPedido, long idQuemFaz) {
        return pedidos.cancelar(idPedido, paraId(idQuemFaz));
    }

    private Pedido montar(NovoPedidoDTO novo) {
        if (novo == null) {
            throw new RegraDeNegocioException("Informe o pedido.");
        }
        Cliente cliente = clientes.buscarPorId(novo.idCliente());
        if (cliente == null) {
            throw new RegraDeNegocioException("O cliente #" + novo.idCliente() + " não foi encontrado.");
        }
        Pedido pedido = new Pedido();
        pedido.setCliente(cliente);
        pedido.setTipoPedido(novo.tipo());
        pedido.setFormaEntrega(novo.formaEntrega());
        pedido.setDataHoraEntrega(novo.dataHoraEntrega());
        pedido.setObservacoes(semBrancos(novo.observacoes()));
        if (novo.formaEntrega() == FormaEntrega.ENTREGA && novo.idEndereco() != 0) {
            pedido.setEndereco(enderecoDoCliente(cliente, novo.idEndereco()));
        }
        for (NovoItemDTO item : novo.itens()) {
            pedido.adicionarItem(montar(item));
        }
        return pedido;
    }

    private ItemPedido montar(NovoItemDTO novo) {
        Produto produto = produtos.buscarPorId(novo.idProduto());
        if (produto == null) {
            throw new RegraDeNegocioException("O produto #" + novo.idProduto() + " não foi encontrado.");
        }
        ItemPedido item = new ItemPedido(produto.getIdProduto(), novo.quantidade(), produto.getPrecoUnitario());
        String observacao = semBrancos(novo.observacao());
        if (observacao != null) {
            item.anotar(observacao);
        }
        for (int idAdicional : new LinkedHashSet<>(novo.adicionais())) {
            Adicional adicional = adicionais.buscarPorId(idAdicional);
            if (adicional == null) {
                throw new RegraDeNegocioException("O adicional #" + idAdicional + " não está mais no cardápio de "
                        + "adicionais. Atualize a tela e escolha de novo.");
            }
            item.adicionarPersonalizacao(new Personalizacao(adicional.getInsumo().getIdInsumo(),
                    adicional.getInsumo().getNome(), TipoPersonalizacao.ADICIONAR, adicional.getQuantidade(),
                    adicional.getPreco()));
        }
        for (int idInsumo : new LinkedHashSet<>(novo.removidos())) {
            ItemReceita daFicha = produto.getItensReceita().stream()
                    .filter(i -> i.getInsumo().getIdInsumo() == idInsumo)
                    .findFirst()
                    .orElseThrow(() -> new RegraDeNegocioException("O insumo #" + idInsumo + " não está na ficha "
                            + "técnica de " + produto.getNome() + ": só dá para tirar um ingrediente da ficha."));
            item.adicionarPersonalizacao(new Personalizacao(idInsumo, daFicha.getInsumo().getNome(),
                    TipoPersonalizacao.REMOVER, daFicha.getQuantidadeUtilizada(), BigDecimal.ZERO));
        }
        return item;
    }

    private static Endereco enderecoDoCliente(Cliente cliente, int idEndereco) {
        for (Endereco endereco : cliente.getEnderecos()) {
            if (endereco.getIdEndereco() == idEndereco) {
                return endereco;
            }
        }
        throw new RegraDeNegocioException("O endereço de entrega não é um dos endereços do cliente.");
    }

    private List<PedidoDTO> paraDTOs(List<Pedido> lista) {
        Map<Integer, String> nomes = nomesDosProdutos();
        Map<Integer, String> nomesDosInsumos = new HashMap<>();
        List<PedidoDTO> dtos = new ArrayList<>();
        for (Pedido pedido : lista) {
            dtos.add(paraDTO(pedido, nomes, nomesDosInsumos));
        }
        return dtos;
    }

    private PedidoDTO paraDTO(Pedido pedido, Map<Integer, String> nomes, Map<Integer, String> nomesDosInsumos) {
        Cliente cliente = pedido.getCliente();
        Endereco endereco = pedido.getEndereco();
        List<ItemPedidoDTO> itens = new ArrayList<>();
        for (ItemPedido item : pedido.getItens()) {
            itens.add(new ItemPedidoDTO(item.getIdProduto(),
                    nomes.getOrDefault(item.getIdProduto(), "Produto #" + item.getIdProduto()),
                    item.getQuantidade(), item.getPrecoUnitario(), item.calcularSubtotal(), item.getObservacao(),
                    item.getPersonalizacoes().stream().map(p -> paraDTO(p, nomesDosInsumos)).toList()));
        }
        return new PedidoDTO(pedido.getIdPedido(), cliente.getIdCliente(), cliente.getNome(), primeiroTelefone(cliente),
                pedido.getDataHoraPedido(), pedido.getDataHoraEntrega(), pedido.getTipoPedido(), pedido.getFormaEntrega(), pedido.getStatusPedido(),
                endereco == null ? null : porExtenso(endereco), endereco == null ? null : endereco.getBairro(),
                pedido.getObservacoes(), itens, pedido.calcularTotal(), pedidos.calcularTaxaDeEntrega(pedido),
                pagamentos.totalPago(pedido.getIdPedido()),
                pedidos.calcularSaldoDevedor(pedido), pedidos.calcularSinalMinimo(pedido));
    }

    private PersonalizacaoDTO paraDTO(Personalizacao personalizacao, Map<Integer, String> nomesDosInsumos) {
        String nome = personalizacao.getNomeInsumo() != null ? personalizacao.getNomeInsumo()
                : nomesDosInsumos.computeIfAbsent(personalizacao.getIdInsumo(), id -> {
                    Insumo insumo = insumos.apply(id);
                    return insumo == null ? "Insumo #" + id : insumo.getNome();
                });
        return new PersonalizacaoDTO(personalizacao.getTipo() == TipoPersonalizacao.ADICIONAR, nome,
                personalizacao.getPrecoAdicional());
    }

    private static FaltaInsumoDTO paraDTO(FaltaInsumo falta) {
        return new FaltaInsumoDTO(falta.idInsumo(), falta.nomeInsumo(), falta.unidadeMedida(),
                falta.necessario(), falta.disponivel());
    }

    private Map<Integer, String> nomesDosProdutos() {
        Map<Integer, String> nomes = new HashMap<>();
        for (Produto produto : produtos.listarTodos()) {
            nomes.put(produto.getIdProduto(), produto.getNome());
        }
        return nomes;
    }

    private static String primeiroTelefone(Cliente cliente) {
        return cliente.getTelefones().isEmpty() ? null : cliente.getTelefones().get(0).getTelefone();
    }

    private static String porExtenso(Endereco endereco) {
        StringBuilder texto = new StringBuilder();
        texto.append(endereco.getRua()).append(", ").append(endereco.getNumero());
        if (endereco.getComplemento() != null && !endereco.getComplemento().isBlank()) {
            texto.append(" - ").append(endereco.getComplemento().trim());
        }
        texto.append(" - ").append(endereco.getBairro())
                .append(", ").append(endereco.getCidade()).append("/").append(endereco.getUf());
        return texto.toString();
    }

    private static String semBrancos(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private static int paraId(long id) {
        return id < 0 || id > Integer.MAX_VALUE ? 0 : (int) id;
    }
}

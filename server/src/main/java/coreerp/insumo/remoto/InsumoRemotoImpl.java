package coreerp.insumo.remoto;

import coreerp.comum.RegraDeNegocioException;
import coreerp.fornecedor.model.Fornecedor;
import coreerp.insumo.InsumoDTO;
import coreerp.insumo.InsumoRemoto;
import coreerp.insumo.MovimentacaoDTO;
import coreerp.insumo.NovoInsumoDTO;
import coreerp.insumo.TipoDeAjuste;
import coreerp.insumo.enums.TipoMovimentacao;
import coreerp.insumo.model.Insumo;
import coreerp.insumo.model.MovimentacaoEstoque;
import coreerp.insumo.service.ConsumoPrevisto;
import coreerp.insumo.service.EstoqueInsumoService;
import coreerp.pedido.model.Pedido;
import coreerp.produto.model.Adicional;
import coreerp.produto.model.Produto;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.service.ConferenciaDePapel;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.text.Collator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * O estoque de insumos pela rede (M03). Os saldos vêm do banco; o consumo previsto, dos pedidos
 * aguardando pagamento com entrega nos próximos 7 dias, pela ficha técnica. O cadastro e a alteração
 * do insumo são só da gestão (o estoque mínimo é do comerciante, RN13) e não mexem no saldo (RN12).
 * A exclusão também é só da gestão, e só sai o insumo fora das fichas técnicas e sem movimentação.
 */
public class InsumoRemotoImpl implements InsumoRemoto {

    /** Quantos dias o consumo previsto olha para a frente. */
    public static final int DIAS_DO_CONSUMO_PREVISTO = 7;
    private static final int TAMANHO_DO_NOME = 120;
    private static final int TAMANHO_DA_UNIDADE = 20;

    private static final int MAXIMO_DE_DIAS_DO_HISTORICO = 365;
    private static final LocalDateTime DESDE_SEMPRE = LocalDate.of(2000, 1, 1).atStartOfDay();

    private final EstoqueInsumoService estoque;
    private final Supplier<List<Pedido>> pedidos;
    private final Supplier<List<Produto>> produtos;
    private final Supplier<List<Fornecedor>> fornecedores;
    private final Supplier<List<Funcionario>> funcionarios;
    private final ConferenciaDePapel papeis;
    private final Clock relogio;
    private final Supplier<List<Adicional>> adicionais;

    /**
     * Monta o estoque pela rede.
     *
     * @param estoque      os saldos e as movimentações
     * @param pedidos      os pedidos do banco, para o consumo previsto
     * @param produtos     os produtos com a ficha técnica
     * @param fornecedores os fornecedores, para o nome nas compras
     * @param funcionarios os funcionários, para o nome de quem registrou
     * @param papeis       a conferência de quem está pedindo
     * @param relogio      de onde vem a data de hoje
     */
    public InsumoRemotoImpl(EstoqueInsumoService estoque, Supplier<List<Pedido>> pedidos,
                            Supplier<List<Produto>> produtos, Supplier<List<Fornecedor>> fornecedores,
                            Supplier<List<Funcionario>> funcionarios, ConferenciaDePapel papeis, Clock relogio) {
        this(estoque, pedidos, produtos, fornecedores, funcionarios, papeis, relogio, List::of);
    }

    /**
     * Monta o estoque pela rede, com o cardápio de adicionais (RN07): o insumo que está nele não
     * pode ser excluído.
     *
     * @param estoque      os saldos e as movimentações
     * @param pedidos      os pedidos do banco, para o consumo previsto
     * @param produtos     os produtos com a ficha técnica
     * @param fornecedores os fornecedores, para o nome nas compras
     * @param funcionarios os funcionários, para o nome de quem registrou
     * @param papeis       a conferência de quem está pedindo
     * @param relogio      de onde vem a data de hoje
     * @param adicionais   o cardápio de adicionais
     */
    public InsumoRemotoImpl(EstoqueInsumoService estoque, Supplier<List<Pedido>> pedidos,
                            Supplier<List<Produto>> produtos, Supplier<List<Fornecedor>> fornecedores,
                            Supplier<List<Funcionario>> funcionarios, ConferenciaDePapel papeis, Clock relogio,
                            Supplier<List<Adicional>> adicionais) {
        this.estoque = estoque;
        this.pedidos = pedidos;
        this.produtos = produtos;
        this.fornecedores = fornecedores;
        this.funcionarios = funcionarios;
        this.papeis = papeis;
        this.relogio = relogio;
        this.adicionais = adicionais;
    }

    @Override
    public List<InsumoDTO> listarInsumos() {
        LocalDateTime limite = LocalDate.now(relogio).plusDays(DIAS_DO_CONSUMO_PREVISTO).atTime(23, 59, 59);
        Map<Integer, ConsumoPrevisto.Reserva> reservas = ConsumoPrevisto.calcular(pedidos.get(), produtos.get(), limite);
        Map<Integer, String> nomesDosFornecedores = nomesDosFornecedores();
        Map<Integer, String> ultimoFornecedor = new HashMap<>();
        for (MovimentacaoEstoque m : estoque.listarMovimentacoesDesde(DESDE_SEMPRE)) {
            if (m.getTipo() == TipoMovimentacao.ENTRADA_COMPRA && m.getIdFornecedor() != null) {
                ultimoFornecedor.putIfAbsent(m.getInsumo().getIdInsumo(), nomesDosFornecedores.get(m.getIdFornecedor()));
            }
        }
        return estoque.listarInsumos().stream()
                .map(i -> paraDTO(i, reservas.get(i.getIdInsumo()), ultimoFornecedor.get(i.getIdInsumo())))
                .toList();
    }

    @Override
    public List<MovimentacaoDTO> listarMovimentacoes(int dias) {
        if (dias < 1 || dias > MAXIMO_DE_DIAS_DO_HISTORICO) {
            throw new RegraDeNegocioException("Escolha de 1 a " + MAXIMO_DE_DIAS_DO_HISTORICO + " dias de histórico.");
        }
        LocalDateTime inicio = LocalDate.now(relogio).minusDays(dias - 1L).atStartOfDay();
        Map<Integer, String> nomesDosFornecedores = nomesDosFornecedores();
        Map<Integer, String> nomesDosFuncionarios = new HashMap<>();
        for (Funcionario f : funcionarios.get()) {
            nomesDosFuncionarios.put(f.getIdFuncionario(), f.getNome());
        }
        return estoque.listarMovimentacoesDesde(inicio).stream()
                .map(m -> new MovimentacaoDTO(m.getIdMovimentacao(), m.getDataHora(), m.getInsumo().getNome(),
                        m.getInsumo().getUnidadeMedida(), m.getTipo().name(), m.getQuantidade(), m.getIdPedido(),
                        m.getIdFornecedor() == null ? null : nomesDosFornecedores.get(m.getIdFornecedor()),
                        m.getMotivo(),
                        m.getIdFuncionario() == null ? null : nomesDosFuncionarios.get(m.getIdFuncionario())))
                .toList();
    }

    @Override
    public InsumoDTO registrarEntrada(long idQuemFaz, int idInsumo, int idFornecedor, BigDecimal quantidade,
                                      BigDecimal custoUnitario) {
        Funcionario quem = papeis.usuario(idQuemFaz);
        if (quantidade == null || quantidade.signum() <= 0) {
            throw new RegraDeNegocioException("Informe a quantidade comprada, maior que zero.");
        }
        if (custoUnitario == null || custoUnitario.signum() < 0) {
            throw new RegraDeNegocioException("Informe o custo pago por unidade (zero ou mais).");
        }
        traduzir(() -> estoque.registrarEntrada(idInsumo, idFornecedor, quantidade, custoUnitario,
                quem.getIdFuncionario()));
        return buscar(idInsumo);
    }

    @Override
    public InsumoDTO registrarAjuste(long idQuemFaz, int idInsumo, TipoDeAjuste tipo, BigDecimal quantidade,
                                     String motivo) {
        Funcionario quem = papeis.usuario(idQuemFaz);
        if (tipo == null) {
            throw new RegraDeNegocioException("Escolha o tipo do ajuste.");
        }
        if (quantidade == null || quantidade.signum() <= 0) {
            throw new RegraDeNegocioException("Informe a quantidade do ajuste, maior que zero.");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new RegraDeNegocioException("Informe o motivo: todo ajuste de estoque fica registrado com ele.");
        }
        int id = quem.getIdFuncionario();
        traduzir(() -> {
            switch (tipo) {
                case PERDA -> estoque.registrarPerda(idInsumo, quantidade, id, motivo);
                case PARA_MAIS -> estoque.registrarAjuste(idInsumo, TipoMovimentacao.AJUSTE_ENTRADA, quantidade, id, motivo);
                case PARA_MENOS -> estoque.registrarAjuste(idInsumo, TipoMovimentacao.AJUSTE_SAIDA, quantidade, id, motivo);
            }
        });
        return buscar(idInsumo);
    }

    @Override
    public InsumoDTO cadastrarInsumo(long idQuemFaz, NovoInsumoDTO novo) {
        Funcionario quem = papeis.gestao(idQuemFaz, "cadastrar insumos");
        Insumo insumo = montar(novo);
        traduzir(() -> estoque.cadastrarInsumo(insumo, quem.getIdFuncionario()));
        return buscar(insumo.getIdInsumo());
    }

    @Override
    public InsumoDTO atualizarInsumo(long idQuemFaz, int idInsumo, NovoInsumoDTO dados) {
        Funcionario quem = papeis.gestao(idQuemFaz, "alterar o cadastro dos insumos");
        Insumo insumo = montar(dados);
        insumo.setIdInsumo(idInsumo);
        traduzir(() -> estoque.atualizarInsumo(insumo, quem.getIdFuncionario()));
        return buscar(idInsumo);
    }

    @Override
    public void excluirInsumo(long idQuemFaz, int idInsumo) {
        Funcionario quem = papeis.gestao(idQuemFaz, "excluir insumos");
        Insumo insumo = estoque.buscarInsumo(idInsumo);
        if (insumo == null) {
            throw new RegraDeNegocioException("O insumo #" + idInsumo + " não foi encontrado.");
        }
        List<String> fichas = produtos.get().stream()
                .filter(p -> p.getItensReceita().stream().anyMatch(i -> i.getInsumo().getIdInsumo() == idInsumo))
                .map(Produto::getNome)
                .sorted(Collator.getInstance(Locale.of("pt", "BR")))
                .toList();
        if (!fichas.isEmpty()) {
            throw new RegraDeNegocioException(insumo.getNome() + " está na ficha técnica de " + String.join(", ", fichas)
                    + " e não pode ser excluído: tire-o " + (fichas.size() == 1 ? "dessa ficha" : "dessas fichas")
                    + " antes (Produtos › Ver ficha › Alterar produto).");
        }
        if (adicionais.get().stream().anyMatch(a -> a.getInsumo().getIdInsumo() == idInsumo)) {
            throw new RegraDeNegocioException(insumo.getNome() + " está no cardápio de adicionais e não pode ser "
                    + "excluído: tire-o de lá antes (Configurações › Adicionais).");
        }
        long personalizados = pedidos.get().stream()
                .filter(p -> p.getItens().stream().anyMatch(i -> i.getPersonalizacoes().stream()
                        .anyMatch(pers -> pers.getIdInsumo() == idInsumo)))
                .count();
        if (personalizados > 0) {
            throw new RegraDeNegocioException(insumo.getNome() + " foi acrescentado ou tirado em " + personalizados
                    + (personalizados == 1 ? " pedido" : " pedidos") + " e não pode ser excluído: o pedido guarda a "
                    + "personalização (RN07).");
        }
        traduzir(() -> estoque.excluirInsumo(idInsumo, quem.getIdFuncionario()));
    }

    /**
     * Monta o insumo com o que veio da tela.
     *
     * @param dados o cadastro
     * @return o insumo, ainda sem gravar
     * @throws RegraDeNegocioException se faltar os dados, o custo ou o mínimo, se o nome ou a unidade
     *                                 forem longos demais, ou se o custo tiver mais de 4 casas
     */
    private static Insumo montar(NovoInsumoDTO dados) {
        if (dados == null) {
            throw new RegraDeNegocioException("Os dados do insumo não foram informados.");
        }
        if (dados.nome() != null && dados.nome().trim().length() > TAMANHO_DO_NOME) {
            throw new RegraDeNegocioException("O nome do insumo pode ter no máximo " + TAMANHO_DO_NOME + " caracteres.");
        }
        if (dados.unidade() != null && dados.unidade().trim().length() > TAMANHO_DA_UNIDADE) {
            throw new RegraDeNegocioException("A unidade pode ter no máximo " + TAMANHO_DA_UNIDADE + " caracteres.");
        }
        if (dados.custoUnitario() == null) {
            throw new RegraDeNegocioException("Informe o custo de uma unidade do insumo (zero ou mais).");
        }
        if (dados.custoUnitario().stripTrailingZeros().scale() > 4) {
            throw new RegraDeNegocioException("O custo deve ter no máximo 4 casas depois da vírgula.");
        }
        Insumo insumo = new Insumo(dados.nome(), dados.unidade(), dados.estoqueMinimo(), dados.custoUnitario());
        insumo.setDataValidade(dados.validade());
        return insumo;
    }

    private InsumoDTO buscar(int idInsumo) {
        return listarInsumos().stream().filter(i -> i.idInsumo() == idInsumo).findFirst()
                .orElseThrow(() -> new RegraDeNegocioException("O insumo #" + idInsumo + " não foi encontrado."));
    }

    private Map<Integer, String> nomesDosFornecedores() {
        Map<Integer, String> nomes = new HashMap<>();
        for (Fornecedor f : fornecedores.get()) {
            nomes.put(f.getIdFornecedor(), f.getNome());
        }
        return nomes;
    }

    /**
     * As regras do estoque usam {@link IllegalArgumentException}; pela rede, elas viram a mensagem
     * para o usuário.
     */
    private static void traduzir(Runnable acao) {
        try {
            acao.run();
        } catch (IllegalArgumentException e) {
            throw new RegraDeNegocioException(e.getMessage());
        }
    }

    /**
     * Monta o que o Estoque mostra de um insumo.
     *
     * @param i                o insumo do banco
     * @param reserva          o consumo previsto, ou {@code null}
     * @param ultimoFornecedor o fornecedor da última compra, ou {@code null}
     * @return o insumo para a tela
     */
    static InsumoDTO paraDTO(Insumo i, ConsumoPrevisto.Reserva reserva, String ultimoFornecedor) {
        BigDecimal consumo = reserva == null ? BigDecimal.ZERO : reserva.quantidade();
        return new InsumoDTO(i.getIdInsumo(), i.getNome(), i.getUnidadeMedida(), i.getQuantidadeEstoque(),
                i.getEstoqueMinimo(), i.getCustoUnitario(), i.getDataValidade(),
                consumo.setScale(3, RoundingMode.HALF_UP), reserva == null ? 0 : reserva.pedidos(), ultimoFornecedor);
    }
}

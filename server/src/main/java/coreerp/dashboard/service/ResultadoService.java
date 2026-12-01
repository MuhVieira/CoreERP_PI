package coreerp.dashboard.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.dashboard.DiaDoResultadoDTO;
import coreerp.dashboard.ProdutoVendidoDTO;
import coreerp.dashboard.ResultadoDoPeriodoDTO;
import coreerp.dashboard.SaldoAReceberDTO;
import coreerp.entrega.model.Entrega;
import coreerp.pagamento.model.Pagamento;
import coreerp.pedido.FormaEntrega;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.model.ItemPedido;
import coreerp.insumo.model.Insumo;
import coreerp.pedido.model.Pedido;
import coreerp.pedido.model.Personalizacao;
import coreerp.produto.model.ItemReceita;
import coreerp.produto.model.Produto;
import coreerp.relatorio.MargemDoPedidoDTO;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/**
 * As contas do resultado da loja (RF16 no painel, RF15 nos relatórios, RN05).
 *
 * <p>Usa só o que está gravado: os pedidos, os pagamentos de cada pedido, as entregas, as fichas
 * técnicas dos produtos e os gastos gerais que o Financeiro informa. Cada fonte chega pelo
 * construtor, para este service não depender de como os outros módulos gravam.</p>
 *
 * <p>Um pedido conta no período pela <b>data do pedido</b>, e os cancelados ficam fora das contas
 * (aparecem só na contagem por status). O custo dos insumos usa a ficha técnica e o custo de hoje
 * de cada insumo: o banco guarda o preço de venda do dia (RN14), mas não o custo do dia. A
 * personalização (RN07) soma o custo do ingrediente acrescentado e desconta o do tirado. Produto
 * sem ficha técnica conta com custo zero.</p>
 */
public class ResultadoService {

    /** O maior período aceito, em dias. */
    public static final int MAIOR_PERIODO_EM_DIAS = 366;

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private final Supplier<List<Pedido>> pedidos;
    private final IntFunction<List<Pagamento>> pagamentosDoPedido;
    private final Supplier<List<Entrega>> entregas;
    private final Supplier<List<Produto>> produtos;
    private final BiFunction<LocalDate, LocalDate, BigDecimal> gastosGerais;
    private final Supplier<List<Insumo>> insumos;

    /**
     * Cria o service com as fontes dos números.
     *
     * @param pedidos            todos os pedidos gravados
     * @param pagamentosDoPedido os pagamentos de um pedido, pelo identificador
     * @param entregas           todas as entregas gravadas
     * @param produtos           os produtos, com a ficha técnica
     * @param gastosGerais       a soma das contas pagas entre duas datas (inclusive); {@code null}
     *                           vale zero
     */
    public ResultadoService(Supplier<List<Pedido>> pedidos, IntFunction<List<Pagamento>> pagamentosDoPedido,
                            Supplier<List<Entrega>> entregas, Supplier<List<Produto>> produtos,
                            BiFunction<LocalDate, LocalDate, BigDecimal> gastosGerais) {
        this(pedidos, pagamentosDoPedido, entregas, produtos, gastosGerais, List::of);
    }

    /**
     * Cria o service com as fontes dos números e os insumos, para o custo dos ingredientes
     * acrescentados na personalização (RN07) que não estão em nenhuma ficha técnica.
     *
     * @param pedidos            todos os pedidos gravados
     * @param pagamentosDoPedido os pagamentos de um pedido, pelo identificador
     * @param entregas           todas as entregas gravadas
     * @param produtos           os produtos, com a ficha técnica
     * @param gastosGerais       a soma das contas pagas entre duas datas (inclusive); {@code null}
     *                           vale zero
     * @param insumos            os insumos, com o custo de hoje
     */
    public ResultadoService(Supplier<List<Pedido>> pedidos, IntFunction<List<Pagamento>> pagamentosDoPedido,
                            Supplier<List<Entrega>> entregas, Supplier<List<Produto>> produtos,
                            BiFunction<LocalDate, LocalDate, BigDecimal> gastosGerais, Supplier<List<Insumo>> insumos) {
        this.insumos = insumos;
        this.pedidos = pedidos;
        this.pagamentosDoPedido = pagamentosDoPedido;
        this.entregas = entregas;
        this.produtos = produtos;
        this.gastosGerais = gastosGerais;
    }

    /**
     * Calcula o resultado entre duas datas.
     *
     * @param inicio o primeiro dia, inclusive
     * @param fim    o último dia, inclusive
     * @return o resultado, com os dias e os produtos vendidos
     * @throws RegraDeNegocioException se faltar uma das datas, se o início for depois do fim ou se o
     *                                 período passar de {@value #MAIOR_PERIODO_EM_DIAS} dias
     */
    public ResultadoDoPeriodoDTO resultadoEntre(LocalDate inicio, LocalDate fim) {
        conferirPeriodo(inicio, fim);
        Map<Integer, Entrega> entregaDoPedido = entregasPorPedido();
        Map<Integer, Produto> produtoPorId = produtosPorId();
        Map<Integer, BigDecimal> custoPorInsumo = custosDosInsumos(produtoPorId);

        Map<StatusPedido, Integer> porStatus = new EnumMap<>(StatusPedido.class);
        Map<LocalDate, BigDecimal[]> porDia = new LinkedHashMap<>();
        for (LocalDate dia = inicio; !dia.isAfter(fim); dia = dia.plusDays(1)) {
            porDia.put(dia, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        }
        Map<Integer, Acumulado> porProduto = new HashMap<>();
        int quantos = 0;
        int entregues = 0;
        BigDecimal faturamento = BigDecimal.ZERO;
        BigDecimal custoInsumos = BigDecimal.ZERO;
        BigDecimal taxas = BigDecimal.ZERO;
        BigDecimal custoEntregas = BigDecimal.ZERO;

        for (Pedido pedido : pedidos.get()) {
            LocalDate dia = pedido.getDataHoraPedido().toLocalDate();
            if (dia.isBefore(inicio) || dia.isAfter(fim)) {
                continue;
            }
            porStatus.merge(pedido.getStatusPedido(), 1, Integer::sum);
            if (pedido.getStatusPedido() == StatusPedido.CANCELADO) {
                continue;
            }
            quantos++;
            if (pedido.getFormaEntrega() == FormaEntrega.ENTREGA) {
                entregues++;
            }
            for (ItemPedido item : pedido.getItens()) {
                Produto produto = produtoPorId.get(item.getIdProduto());
                porProduto.computeIfAbsent(item.getIdProduto(), id -> new Acumulado(id, produto))
                        .somar(item.getQuantidade(), item.calcularSubtotal(), custoDoItem(item, produto, custoPorInsumo));
            }
            Contas contas = contasDoPedido(pedido, entregaDoPedido, produtoPorId, custoPorInsumo);
            faturamento = faturamento.add(contas.receita());
            custoInsumos = custoInsumos.add(contas.custoInsumos());
            taxas = taxas.add(contas.taxas());
            custoEntregas = custoEntregas.add(contas.custoEntrega());
            BigDecimal[] doDia = porDia.get(dia);
            doDia[0] = doDia[0].add(contas.receita());
            doDia[1] = doDia[1].add(contas.receita().subtract(contas.custoInsumos()));
        }

        List<DiaDoResultadoDTO> dias = new ArrayList<>();
        porDia.forEach((dia, valores) -> dias.add(new DiaDoResultadoDTO(dia, emReais(valores[0]), emReais(valores[1]))));
        List<ProdutoVendidoDTO> vendidos = porProduto.values().stream()
                .map(Acumulado::paraDTO)
                .sorted(Comparator.comparing(ProdutoVendidoDTO::receita).reversed()
                        .thenComparing(ProdutoVendidoDTO::nome))
                .toList();
        BigDecimal gastos = gastosGerais.apply(inicio, fim);
        return new ResultadoDoPeriodoDTO(inicio, fim, quantos, entregues, quantos - entregues, emReais(faturamento),
                emReais(custoInsumos), emReais(taxas), emReais(custoEntregas),
                gastos == null ? ZERO : emReais(gastos), porStatus, dias, vendidos);
    }

    /**
     * Calcula o lucro de cada pedido do período pela RN05 (relatório de margem por pedido, RF15). Os
     * pedidos contam pela data do pedido, sem os cancelados, como em {@link #resultadoEntre}.
     *
     * @param inicio o primeiro dia, inclusive
     * @param fim    o último dia, inclusive
     * @return as margens, do pedido mais antigo para o mais recente
     * @throws RegraDeNegocioException se o período estiver errado (as mesmas regras de
     *                                 {@link #resultadoEntre})
     */
    public List<MargemDoPedidoDTO> margensEntre(LocalDate inicio, LocalDate fim) {
        conferirPeriodo(inicio, fim);
        Map<Integer, Entrega> entregaDoPedido = entregasPorPedido();
        Map<Integer, Produto> produtoPorId = produtosPorId();
        Map<Integer, BigDecimal> custoPorInsumo = custosDosInsumos(produtoPorId);
        List<MargemDoPedidoDTO> margens = new ArrayList<>();
        for (Pedido pedido : pedidos.get()) {
            LocalDate dia = pedido.getDataHoraPedido().toLocalDate();
            if (dia.isBefore(inicio) || dia.isAfter(fim) || pedido.getStatusPedido() == StatusPedido.CANCELADO) {
                continue;
            }
            Contas contas = contasDoPedido(pedido, entregaDoPedido, produtoPorId, custoPorInsumo);
            margens.add(new MargemDoPedidoDTO(pedido.getIdPedido(),
                    pedido.getCliente() == null ? "" : pedido.getCliente().getNome(), pedido.getDataHoraPedido(),
                    emReais(contas.receita()), emReais(contas.custoInsumos()), emReais(contas.taxas()),
                    emReais(contas.custoEntrega())));
        }
        margens.sort(Comparator.comparing(MargemDoPedidoDTO::dataHoraPedido).thenComparingInt(MargemDoPedidoDTO::idPedido));
        return margens;
    }

    /**
     * Lista os pedidos em aberto (nem concluídos nem cancelados, de qualquer data) que ainda têm
     * saldo a receber. O saldo é o mesmo da tela de Pedidos: o total dos itens menos os pagamentos.
     *
     * @return os saldos, do pedido mais antigo para o mais recente
     */
    public List<SaldoAReceberDTO> saldosAReceber() {
        List<SaldoAReceberDTO> saldos = new ArrayList<>();
        for (Pedido pedido : pedidos.get()) {
            StatusPedido status = pedido.getStatusPedido();
            if (status == StatusPedido.CANCELADO || status == StatusPedido.CONCLUIDO) {
                continue;
            }
            BigDecimal pago = BigDecimal.ZERO;
            for (Pagamento pagamento : pagamentosDoPedido.apply(pedido.getIdPedido())) {
                pago = pago.add(pagamento.getValorPago());
            }
            BigDecimal total = pedido.calcularTotal();
            if (total.compareTo(pago) > 0) {
                saldos.add(new SaldoAReceberDTO(pedido.getIdPedido(),
                        pedido.getCliente() == null ? "" : pedido.getCliente().getNome(), status,
                        pedido.getDataHoraPedido(), emReais(total), emReais(pago)));
            }
        }
        saldos.sort(Comparator.comparing(SaldoAReceberDTO::dataHoraPedido).thenComparingInt(SaldoAReceberDTO::idPedido));
        return saldos;
    }

    private static void conferirPeriodo(LocalDate inicio, LocalDate fim) {
        if (inicio == null || fim == null) {
            throw new RegraDeNegocioException("Informe o começo e o fim do período.");
        }
        if (inicio.isAfter(fim)) {
            throw new RegraDeNegocioException("O começo do período precisa ser antes do fim.");
        }
        if (ChronoUnit.DAYS.between(inicio, fim) + 1 > MAIOR_PERIODO_EM_DIAS) {
            throw new RegraDeNegocioException("Escolha um período de até " + MAIOR_PERIODO_EM_DIAS + " dias.");
        }
    }

    private Map<Integer, Entrega> entregasPorPedido() {
        Map<Integer, Entrega> porPedido = new HashMap<>();
        for (Entrega entrega : entregas.get()) {
            porPedido.put(entrega.getIdPedido(), entrega);
        }
        return porPedido;
    }

    private Map<Integer, Produto> produtosPorId() {
        Map<Integer, Produto> porId = new HashMap<>();
        for (Produto produto : produtos.get()) {
            porId.put(produto.getIdProduto(), produto);
        }
        return porId;
    }

    private Map<Integer, BigDecimal> custosDosInsumos(Map<Integer, Produto> produtoPorId) {
        Map<Integer, BigDecimal> custos = new HashMap<>();
        for (Produto produto : produtoPorId.values()) {
            for (ItemReceita item : produto.getItensReceita()) {
                custos.put(item.getInsumo().getIdInsumo(), item.getInsumo().getCustoUnitario());
            }
        }
        for (Insumo insumo : insumos.get()) {
            custos.put(insumo.getIdInsumo(), insumo.getCustoUnitario());
        }
        return custos;
    }

    private Contas contasDoPedido(Pedido pedido, Map<Integer, Entrega> entregaDoPedido, Map<Integer, Produto> produtoPorId,
                                  Map<Integer, BigDecimal> custoPorInsumo) {
        BigDecimal receita = pedido.calcularTotal();
        BigDecimal custoInsumos = BigDecimal.ZERO;
        for (ItemPedido item : pedido.getItens()) {
            custoInsumos = custoInsumos.add(custoDoItem(item, produtoPorId.get(item.getIdProduto()), custoPorInsumo));
        }
        BigDecimal custoEntrega = BigDecimal.ZERO;
        Entrega entrega = entregaDoPedido.get(pedido.getIdPedido());
        if (entrega != null) {
            receita = receita.add(entrega.getTaxaCobradaCliente());
            custoEntrega = entrega.getCustoEntrega();
        }
        BigDecimal taxas = BigDecimal.ZERO;
        for (Pagamento pagamento : pagamentosDoPedido.apply(pedido.getIdPedido())) {
            taxas = taxas.add(pagamento.getTaxaAplicada());
        }
        return new Contas(receita, custoInsumos, taxas, custoEntrega);
    }

    private static BigDecimal custoDoItem(ItemPedido item, Produto produto, Map<Integer, BigDecimal> custoPorInsumo) {
        BigDecimal unitario = produto == null ? BigDecimal.ZERO : produto.calcularCusto();
        for (Map.Entry<Integer, BigDecimal> variacao
                : Personalizacao.variacoesPorUnidade(item.getPersonalizacoes()).entrySet()) {
            unitario = unitario.add(variacao.getValue()
                    .multiply(custoPorInsumo.getOrDefault(variacao.getKey(), BigDecimal.ZERO)));
        }
        return unitario.max(BigDecimal.ZERO).multiply(BigDecimal.valueOf(item.getQuantidade()));
    }

    /** As contas de um pedido pela RN05, antes de arredondar. */
    private record Contas(BigDecimal receita, BigDecimal custoInsumos, BigDecimal taxas, BigDecimal custoEntrega) {
    }

    private static BigDecimal emReais(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    /** O que um produto somou no período, enquanto as contas são feitas. */
    private static final class Acumulado {
        private final int idProduto;
        private final String nome;
        private int quantidade;
        private BigDecimal receita = BigDecimal.ZERO;
        private BigDecimal custo = BigDecimal.ZERO;

        Acumulado(int idProduto, Produto produto) {
            this.idProduto = idProduto;
            this.nome = produto == null ? "Produto #" + idProduto : produto.getNome();
        }

        void somar(int unidades, BigDecimal subtotal, BigDecimal custoDasUnidades) {
            quantidade += unidades;
            receita = receita.add(subtotal);
            custo = custo.add(custoDasUnidades);
        }

        ProdutoVendidoDTO paraDTO() {
            return new ProdutoVendidoDTO(idProduto, nome, quantidade, emReais(receita), emReais(custo));
        }
    }
}

package coreerp.financeiro.dao;

import coreerp.comum.RegraDeNegocioException;
import coreerp.financeiro.model.ContaReceber;
import coreerp.financeiro.model.Recebimento;
import coreerp.pagamento.FormaPagamento;
import coreerp.pagamento.TipoPagamento;
import coreerp.pagamento.model.Pagamento;
import coreerp.pedido.FormaEntrega;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.TipoPedido;
import coreerp.pedido.model.Pedido;
import coreerp.pedido.service.TaxaDeEntregaDoPedido;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * As contas a receber montadas a partir dos pedidos e dos pagamentos gravados (RF04): cada pedido é
 * uma conta, com o número do pedido, o total dos itens mais a taxa de entrega cobrada do cliente
 * (RF08) e os pagamentos registrados.
 *
 * <p>Não há tabela própria: a conta nasce com o pedido e muda com os pagamentos, então nada fica
 * duplicado. Por isso {@link #salvar} recusa conta avulsa. Um valor recebido pela tela do Financeiro
 * vira um pagamento do pedido (M06), pelo {@link RegistroDeRecebimento}.</p>
 */
public class ContaReceberPelosPedidosDAO implements ContaReceberDAO {

    /** Grava um valor recebido como pagamento do pedido. */
    @FunctionalInterface
    public interface RegistroDeRecebimento {

        /**
         * Registra o pagamento.
         *
         * @param idPedido o pedido
         * @param valor    o valor recebido
         * @param forma    como foi recebido
         * @param tipo     sinal, integral ou quitação
         * @throws RegraDeNegocioException se o pagamento for recusado pelas regras do M06
         */
        void registrar(int idPedido, BigDecimal valor, FormaPagamento forma, TipoPagamento tipo);
    }

    private final Supplier<List<Pedido>> pedidos;
    private final Supplier<List<Pagamento>> pagamentos;
    private final RegistroDeRecebimento registro;
    private final TaxaDeEntregaDoPedido taxaDeEntrega;

    /**
     * Cria o DAO sobre os pedidos e os pagamentos gravados.
     *
     * @param pedidos    de onde vêm os pedidos, lidos a cada consulta
     * @param pagamentos de onde vêm os pagamentos, lidos a cada consulta
     * @param registro   como gravar um valor recebido pela tela do Financeiro
     */
    public ContaReceberPelosPedidosDAO(Supplier<List<Pedido>> pedidos, Supplier<List<Pagamento>> pagamentos,
                                       RegistroDeRecebimento registro) {
        this(pedidos, pagamentos, registro, TaxaDeEntregaDoPedido.NENHUMA);
    }

    /**
     * Cria o DAO sobre os pedidos e os pagamentos gravados, com a taxa de entrega de cada pedido
     * somada ao valor da conta.
     *
     * @param pedidos       de onde vêm os pedidos, lidos a cada consulta
     * @param pagamentos    de onde vêm os pagamentos, lidos a cada consulta
     * @param registro      como gravar um valor recebido pela tela do Financeiro
     * @param taxaDeEntrega a taxa de entrega cobrada de cada pedido (M07)
     */
    public ContaReceberPelosPedidosDAO(Supplier<List<Pedido>> pedidos, Supplier<List<Pagamento>> pagamentos,
                                       RegistroDeRecebimento registro, TaxaDeEntregaDoPedido taxaDeEntrega) {
        this.pedidos = pedidos;
        this.pagamentos = pagamentos;
        this.registro = registro;
        this.taxaDeEntrega = taxaDeEntrega;
    }

    /**
     * Sempre recusa: a conta a receber nasce com o pedido.
     *
     * @param conta a conta
     * @throws RegraDeNegocioException sempre
     */
    @Override
    public void salvar(ContaReceber conta) {
        throw new RegraDeNegocioException("As contas a receber nascem dos pedidos: registre um pedido.");
    }

    /**
     * Grava como pagamento do pedido cada valor recebido que a conta tem a mais que os pagamentos já
     * gravados. O tipo é integral (o primeiro, cobrindo o total), quitação (zera o saldo) ou sinal
     * (parte do valor).
     *
     * @param conta a conta, com o valor novo já recebido
     * @throws RegraDeNegocioException se a forma não for aceita nos pedidos ou se o M06 recusar o pagamento
     */
    @Override
    public void atualizar(ContaReceber conta) {
        int idPedido = conta.getIdPedido();
        List<Recebimento> recebidos = conta.getRecebimentos();
        int jaGravados = doPedido(pagamentos.get(), idPedido).size();
        BigDecimal somaAnterior = BigDecimal.ZERO;
        for (int i = 0; i < recebidos.size(); i++) {
            Recebimento r = recebidos.get(i);
            if (i >= jaGravados) {
                BigDecimal restante = conta.getValorTotal().subtract(somaAnterior).subtract(r.valor());
                TipoPagamento tipo = i == 0 && restante.signum() <= 0 ? TipoPagamento.INTEGRAL
                        : i > 0 && restante.signum() <= 0 ? TipoPagamento.QUITACAO : TipoPagamento.SINAL;
                registro.registrar(idPedido, r.valor(), forma(r.formaPagamento()), tipo);
            }
            somaAnterior = somaAnterior.add(r.valor());
        }
    }

    @Override
    public ContaReceber buscarPorId(long id) {
        return buscarPorPedido((int) id);
    }

    @Override
    public ContaReceber buscarPorPedido(int idPedido) {
        for (ContaReceber conta : listarTodas()) {
            if (conta.getIdPedido() == idPedido) {
                return conta;
            }
        }
        return null;
    }

    @Override
    public List<ContaReceber> listarTodas() {
        Map<Integer, List<Pagamento>> porPedido = pagamentos.get().stream()
                .collect(Collectors.groupingBy(Pagamento::getIdPedido));
        List<ContaReceber> contas = new ArrayList<>();
        for (Pedido pedido : pedidos.get()) {
            List<Recebimento> recebidos = porPedido.getOrDefault(pedido.getIdPedido(), List.of()).stream()
                    .sorted(Comparator.comparing(Pagamento::getDataHoraPagamento).thenComparingInt(Pagamento::getIdPagamento))
                    .map(p -> new Recebimento(p.getValorPago(), p.getDataHoraPagamento().toLocalDate(),
                            p.getFormaPagamento().getNomeExibicao()))
                    .toList();
            contas.add(ContaReceber.doPedido(pedido.getIdPedido(), pedido.getCliente().getNome(), descricao(pedido),
                    valorDaConta(pedido), vencimento(pedido), recebidos,
                    pedido.getStatusPedido() == StatusPedido.CANCELADO));
        }
        contas.sort(Comparator.comparing(ContaReceber::getVencimento).thenComparingLong(ContaReceber::getId));
        return contas;
    }

    private BigDecimal valorDaConta(Pedido pedido) {
        BigDecimal taxa = taxaDeEntrega.taxaDe(pedido.getIdPedido());
        return taxa == null ? pedido.calcularTotal() : pedido.calcularTotal().add(taxa);
    }

    /**
     * Converte o nome da forma mostrado na tela na forma aceita nos pedidos.
     *
     * @param nome o nome, ex.: "Pix" ou "Cartão de crédito"
     * @return a forma
     * @throws RegraDeNegocioException se o nome não for de uma forma aceita nos pedidos
     */
    static FormaPagamento forma(String nome) {
        for (FormaPagamento forma : FormaPagamento.values()) {
            if (forma.getNomeExibicao().equalsIgnoreCase(nome == null ? "" : nome.trim())) {
                return forma;
            }
        }
        throw new RegraDeNegocioException("A forma \"" + nome + "\" não é aceita nos pedidos: use dinheiro, Pix, "
                + "cartão de crédito, cartão de débito ou boleto.");
    }

    private static List<Pagamento> doPedido(List<Pagamento> todos, int idPedido) {
        return todos.stream().filter(p -> p.getIdPedido() == idPedido).toList();
    }

    private static LocalDate vencimento(Pedido pedido) {
        return (pedido.getDataHoraEntrega() != null ? pedido.getDataHoraEntrega() : pedido.getDataHoraPedido())
                .toLocalDate();
    }

    private static String descricao(Pedido pedido) {
        String tipo = pedido.getTipoPedido() == TipoPedido.ENCOMENDA ? "Encomenda" : "Balcão";
        String como = pedido.getFormaEntrega() == FormaEntrega.ENTREGA ? "entrega" : "retirada";
        String observacoes = pedido.getObservacoes();
        return observacoes == null || observacoes.isBlank() ? tipo + " · " + como : tipo + " · " + observacoes.trim();
    }
}

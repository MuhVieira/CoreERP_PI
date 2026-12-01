package coreerp.pagamento.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.pagamento.FormaPagamento;
import coreerp.pagamento.TipoPagamento;
import coreerp.pagamento.dao.PagamentoDAO;
import coreerp.pagamento.model.Pagamento;
import coreerp.pedido.dao.PedidoDAO;
import coreerp.pedido.StatusPedido;
import coreerp.pedido.model.Pedido;
import coreerp.pedido.service.PagamentosDoPedido;
import coreerp.pedido.service.TaxaDeEntregaDoPedido;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Regras dos pagamentos dos pedidos (M06): registrar o que o cliente pagou (RF06, RN11) e somar o
 * total pago de cada pedido, que o {@code PedidoService} usa no sinal (RN02) e no saldo (RN04).
 *
 * <p>É a implementação de verdade do {@link PagamentosDoPedido}. O saldo devedor é o total dos
 * itens do pedido mais a taxa de entrega cobrada do cliente (RF08), menos os valores pagos, sem
 * descontar as taxas da forma de pagamento: essa taxa é custo da loja, não dívida do cliente
 * (RN04, RN05).</p>
 *
 * <p>O tipo do pagamento precisa combinar com o valor: {@link TipoPagamento#INTEGRAL} paga o total
 * de uma vez, sem pagamento anterior; {@link TipoPagamento#QUITACAO} paga o que falta depois de um
 * pagamento; {@link TipoPagamento#SINAL} paga só uma parte e deixa saldo.</p>
 */
public class PagamentoService implements PagamentosDoPedido {

    private static final Locale BRASIL = Locale.of("pt", "BR");
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);
    private static final DateTimeFormatter DATA_E_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final PagamentoDAO dao;
    private final PedidoDAO pedidos;
    private final Supplier<TaxasDePagamento> taxas;
    private final TaxaDeEntregaDoPedido taxaDeEntrega;
    private final Clock relogio;

    /**
     * Cria o service de pagamentos.
     *
     * @param dao     onde os pagamentos são gravados
     * @param pedidos onde os pedidos são lidos, para conferir o status e o saldo
     * @param taxas   o percentual da taxa de cada forma de pagamento, sempre o mesmo
     * @param relogio o relógio usado quando o pagamento é registrado sem data e hora
     */
    public PagamentoService(PagamentoDAO dao, PedidoDAO pedidos, TaxasDePagamento taxas, Clock relogio) {
        this(dao, pedidos, () -> taxas, relogio);
    }

    /**
     * Cria o service de pagamentos com as taxas configuráveis (M12): elas são lidas a cada
     * pagamento, então a taxa nova vale no próximo pagamento registrado.
     *
     * @param dao     onde os pagamentos são gravados
     * @param pedidos onde os pedidos são lidos, para conferir o status e o saldo
     * @param taxas   de onde vem o percentual da taxa de cada forma de pagamento
     * @param relogio o relógio usado quando o pagamento é registrado sem data e hora
     */
    public PagamentoService(PagamentoDAO dao, PedidoDAO pedidos, Supplier<TaxasDePagamento> taxas, Clock relogio) {
        this(dao, pedidos, taxas, TaxaDeEntregaDoPedido.NENHUMA, relogio);
    }

    /**
     * Cria o service de pagamentos com as taxas configuráveis e a taxa de entrega cobrada de cada
     * pedido, que entra no saldo devedor (RN04).
     *
     * @param dao           onde os pagamentos são gravados
     * @param pedidos       onde os pedidos são lidos, para conferir o status e o saldo
     * @param taxas         de onde vem o percentual da taxa de cada forma de pagamento
     * @param taxaDeEntrega a taxa de entrega cobrada de cada pedido (M07)
     * @param relogio       o relógio usado quando o pagamento é registrado sem data e hora
     */
    public PagamentoService(PagamentoDAO dao, PedidoDAO pedidos, Supplier<TaxasDePagamento> taxas,
                            TaxaDeEntregaDoPedido taxaDeEntrega, Clock relogio) {
        this.dao = dao;
        this.pedidos = pedidos;
        this.taxas = taxas;
        this.taxaDeEntrega = taxaDeEntrega;
        this.relogio = relogio;
    }

    /**
     * Registra um pagamento recebido (RF06, RN11), já com a taxa da forma de pagamento
     * descontada no valor líquido.
     *
     * @param idPedido o identificador do pedido pago
     * @param valor    o valor recebido do cliente, até o saldo devedor
     * @param forma    a forma de pagamento
     * @param tipo     o tipo do pagamento, que precisa combinar com o valor
     * @param dataHora quando o pagamento foi recebido; {@code null} usa a data e a hora atuais
     * @return o pagamento gravado, com o identificador, a taxa e o valor líquido
     * @throws RegraDeNegocioException se o valor, a forma ou o tipo forem inválidos, se a data e a
     *         hora forem futuras ou anteriores ao registro do pedido, se o pedido não existir, estiver
     *         cancelado, concluído ou quitado, se o valor passar do saldo devedor ou se o tipo não
     *         combinar com o valor
     */
    public Pagamento registrar(int idPedido, BigDecimal valor, FormaPagamento forma, TipoPagamento tipo,
                               LocalDateTime dataHora) {
        LocalDateTime agora = LocalDateTime.now(relogio);
        LocalDateTime quando = dataHora != null ? dataHora : agora;
        if (quando.isAfter(agora)) {
            throw new RegraDeNegocioException("A data e a hora do pagamento não podem ser depois de agora.");
        }
        Pagamento pagamento = new Pagamento(idPedido, valor, forma, tipo, taxas.get().percentualDe(forma), quando);

        Pedido pedido = pedidos.buscarPorId(idPedido);
        if (pedido == null) {
            throw new RegraDeNegocioException("O pedido #" + idPedido + " não foi encontrado.");
        }
        if (pedido.getStatusPedido() == StatusPedido.CANCELADO) {
            throw new RegraDeNegocioException("O pedido #" + idPedido + " foi cancelado e não recebe pagamentos.");
        }
        if (pedido.getStatusPedido() == StatusPedido.CONCLUIDO) {
            throw new RegraDeNegocioException("O pedido #" + idPedido + " já foi concluído e não recebe pagamentos.");
        }
        if (pedido.getDataHoraPedido() != null && quando.isBefore(pedido.getDataHoraPedido())) {
            throw new RegraDeNegocioException("A data e a hora do pagamento não podem ser antes do registro do pedido #"
                    + idPedido + ", em " + DATA_E_HORA.format(pedido.getDataHoraPedido()) + ".");
        }

        List<Pagamento> anteriores = dao.listarPorPedido(idPedido);
        BigDecimal saldo = saldoDe(pedido, somar(anteriores));
        if (saldo.signum() == 0) {
            throw new RegraDeNegocioException("O pedido #" + idPedido + " já está quitado.");
        }
        int comparacao = pagamento.getValorPago().compareTo(saldo);
        if (comparacao > 0) {
            throw new RegraDeNegocioException("O valor de " + emReais(pagamento.getValorPago())
                    + " é maior que o saldo devedor do pedido #" + idPedido + ", de " + emReais(saldo) + ".");
        }
        conferirTipo(tipo, comparacao == 0, anteriores.isEmpty(), saldo);

        dao.salvar(pagamento);
        return pagamento;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Soma o valor pago de cada pagamento, sem descontar as taxas.</p>
     *
     * @return o total pago, com 2 casas
     */
    @Override
    public BigDecimal totalPago(int idPedido) {
        return somar(dao.listarPorPedido(idPedido));
    }

    /**
     * Lista os pagamentos de um pedido, para a tela de detalhe mostrar o histórico.
     *
     * @param idPedido o identificador do pedido
     * @return os pagamentos, do mais antigo para o mais novo, ou uma lista vazia
     */
    public List<Pagamento> listarDoPedido(int idPedido) {
        return dao.listarPorPedido(idPedido);
    }

    private static void conferirTipo(TipoPagamento tipo, boolean quitaOPedido, boolean primeiroPagamento,
                                     BigDecimal saldo) {
        switch (tipo) {
            case SINAL -> {
                if (quitaOPedido) {
                    throw new RegraDeNegocioException("Esse valor quita o pedido: registre como "
                            + (primeiroPagamento ? TipoPagamento.INTEGRAL : TipoPagamento.QUITACAO).getNomeExibicao()
                            + ", e não como Sinal.");
                }
            }
            case INTEGRAL -> {
                if (!primeiroPagamento) {
                    throw new RegraDeNegocioException("O pedido já tem pagamento: o que falta é Quitação, e não Integral.");
                }
                if (!quitaOPedido) {
                    throw new RegraDeNegocioException("Integral é o total do pedido, de " + emReais(saldo)
                            + ". Para pagar só uma parte, registre como Sinal.");
                }
            }
            case QUITACAO -> {
                if (primeiroPagamento) {
                    throw new RegraDeNegocioException("O pedido não tem pagamento anterior: registre como "
                            + (quitaOPedido ? TipoPagamento.INTEGRAL : TipoPagamento.SINAL).getNomeExibicao()
                            + ", e não como Quitação.");
                }
                if (!quitaOPedido) {
                    throw new RegraDeNegocioException("A quitação precisa pagar todo o saldo, de " + emReais(saldo)
                            + ". Para pagar só uma parte, registre como Sinal.");
                }
            }
        }
    }

    private static BigDecimal somar(List<Pagamento> pagamentos) {
        BigDecimal total = ZERO;
        for (Pagamento pagamento : pagamentos) {
            total = total.add(pagamento.getValorPago());
        }
        return total;
    }

    private BigDecimal saldoDe(Pedido pedido, BigDecimal pago) {
        BigDecimal taxa = taxaDeEntrega.taxaDe(pedido.getIdPedido());
        BigDecimal saldo = pedido.calcularTotal()
                .add(taxa == null ? ZERO : taxa)
                .subtract(pago)
                .setScale(2, RoundingMode.HALF_UP);
        return saldo.signum() > 0 ? saldo : ZERO;
    }

    private static String emReais(BigDecimal valor) {
        return String.format(BRASIL, "R$ %,.2f", valor);
    }
}

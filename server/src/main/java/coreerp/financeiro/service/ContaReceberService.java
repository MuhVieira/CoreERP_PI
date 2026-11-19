package coreerp.financeiro.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.financeiro.dao.ContaReceberDAO;
import coreerp.financeiro.model.ContaReceber;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Regras das contas a receber (M08, RF04).
 *
 * <p><b>Para a Dupla 1 (Pedidos e Pagamentos):</b> a conta a receber nasce do pedido. O
 * {@code PedidoService} chama {@link #gerarParaPedido} quando o pedido é aprovado, e o
 * {@code PagamentoService} chama {@link #registrarRecebimentoDoPedido} a cada pagamento
 * registrado (sinal ou saldo). Se o pedido for cancelado antes de qualquer pagamento,
 * chama {@link #cancelarDoPedido}. Tudo isso acontece dentro do servidor.</p>
 */
public class ContaReceberService {

    private final ContaReceberDAO dao;
    private final Clock relogio;

    /**
     * Cria o service.
     *
     * @param dao     onde as contas ficam guardadas
     * @param relogio de onde vem a data de hoje
     */
    public ContaReceberService(ContaReceberDAO dao, Clock relogio) {
        this.dao = dao;
        this.relogio = relogio;
    }

    /**
     * Cria a conta a receber de um pedido. Cada pedido tem uma conta só.
     *
     * @param idPedido   número do pedido
     * @param cliente    nome do cliente (obrigatório)
     * @param descricao  resumo do pedido, ex.: "Bolo de casamento" (opcional)
     * @param valorTotal total do pedido, maior que zero
     * @param vencimento data prevista para receber o saldo, normalmente o dia da entrega (obrigatório)
     * @return a conta criada
     * @throws RegraDeNegocioException se o pedido já tiver conta, se faltar o cliente ou o vencimento,
     *                                 ou se o total não for maior que zero
     */
    public ContaReceber gerarParaPedido(int idPedido, String cliente, String descricao,
                                        BigDecimal valorTotal, LocalDate vencimento) {
        if (dao.buscarPorPedido(idPedido) != null) {
            throw new RegraDeNegocioException("O pedido #" + idPedido + " já tem conta a receber.");
        }
        if (cliente == null || cliente.isBlank()) {
            throw new RegraDeNegocioException("Informe o cliente da conta a receber.");
        }
        if (valorTotal == null || valorTotal.signum() <= 0) {
            throw new RegraDeNegocioException("O valor a receber deve ser maior que zero.");
        }
        if (vencimento == null) {
            throw new RegraDeNegocioException("Informe a data prevista para receber.");
        }
        ContaReceber conta = new ContaReceber(idPedido, cliente.trim(),
                descricao == null ? "" : descricao.trim(), valorTotal, vencimento);
        dao.salvar(conta);
        return conta;
    }

    /**
     * Registra um valor recebido hoje numa conta (pela tela do Financeiro).
     *
     * @param idConta        a conta
     * @param valor          quanto foi recebido (o saldo inteiro ou uma parte)
     * @param formaPagamento como foi recebido, ex.: "Pix"
     * @return a conta atualizada
     * @throws RegraDeNegocioException se a conta não existir, se faltar a forma, se a conta não estiver
     *                                 pendente, ou se o valor for zero ou maior que o saldo
     */
    public ContaReceber registrarRecebimento(long idConta, BigDecimal valor, String formaPagamento) {
        ContaReceber conta = dao.buscarPorId(idConta);
        if (conta == null) {
            throw new RegraDeNegocioException("A conta a receber " + idConta + " não foi encontrada.");
        }
        return receber(conta, valor, formaPagamento);
    }

    /**
     * Registra um valor recebido hoje na conta de um pedido (usado pelo módulo de Pagamentos).
     *
     * @param idPedido       número do pedido
     * @param valor          quanto foi recebido
     * @param formaPagamento como foi recebido
     * @return a conta atualizada
     * @throws RegraDeNegocioException se o pedido não tiver conta, ou pelas mesmas regras de {@link #registrarRecebimento}
     */
    public ContaReceber registrarRecebimentoDoPedido(int idPedido, BigDecimal valor, String formaPagamento) {
        return receber(buscarDoPedido(idPedido), valor, formaPagamento);
    }

    /**
     * Cancela a conta de um pedido cancelado, se nada tiver sido recebido.
     *
     * @param idPedido número do pedido
     * @param motivo   por que o pedido foi cancelado (obrigatório)
     * @return a conta atualizada
     * @throws RegraDeNegocioException se o pedido não tiver conta, se faltar o motivo, ou se a conta
     *                                 não estiver pendente ou já tiver valor recebido
     */
    public ContaReceber cancelarDoPedido(int idPedido, String motivo) {
        ContaReceber conta = buscarDoPedido(idPedido);
        if (motivo == null || motivo.isBlank()) {
            throw new RegraDeNegocioException("Informe o motivo do cancelamento.");
        }
        conta.cancelar(motivo.trim());
        dao.atualizar(conta);
        return conta;
    }

    /**
     * Lista todas as contas a receber.
     *
     * @return as contas, na ordem em que foram criadas
     */
    public List<ContaReceber> listarTodas() {
        return dao.listarTodas();
    }

    /**
     * A data de hoje, segundo o relógio do service.
     *
     * @return a data de hoje
     */
    public LocalDate hoje() {
        return LocalDate.now(relogio);
    }

    private ContaReceber receber(ContaReceber conta, BigDecimal valor, String formaPagamento) {
        if (formaPagamento == null || formaPagamento.isBlank()) {
            throw new RegraDeNegocioException("Informe como o valor foi recebido (ex.: Pix, dinheiro).");
        }
        conta.receber(valor, hoje(), formaPagamento.trim());
        dao.atualizar(conta);
        return conta;
    }

    private ContaReceber buscarDoPedido(int idPedido) {
        ContaReceber conta = dao.buscarPorPedido(idPedido);
        if (conta == null) {
            throw new RegraDeNegocioException("O pedido #" + idPedido + " não tem conta a receber.");
        }
        return conta;
    }
}

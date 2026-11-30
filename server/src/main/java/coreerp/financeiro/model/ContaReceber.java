package coreerp.financeiro.model;

import coreerp.comum.RegraDeNegocioException;
import coreerp.financeiro.SituacaoConta;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Uma conta a receber (M08, RF04), normalmente gerada por um pedido.
 *
 * <p>O valor pode ser recebido em partes. O saldo é sempre o total menos a soma do que
 * já foi recebido (RN04), e a conta passa para {@link SituacaoConta#PAGA} sozinha quando
 * o saldo chega a zero.</p>
 *
 * <p>As anotações do Hibernate entram quando o banco estiver ligado no servidor.</p>
 */
public class ContaReceber {

    private long id;
    private Integer idPedido;
    private String cliente;
    private String descricao;
    private BigDecimal valorTotal;
    private LocalDate vencimento;
    private SituacaoConta situacao = SituacaoConta.PENDENTE;
    private final List<Recebimento> recebimentos = new ArrayList<>();
    private String motivoCancelamento;

    /**
     * Cria uma conta pendente, sem nada recebido. Os dados são conferidos pelo {@code ContaReceberService}.
     *
     * @param idPedido   número do pedido que gerou a conta, ou {@code null}
     * @param cliente    quem vai pagar
     * @param descricao  o que é a conta
     * @param valorTotal valor total a receber
     * @param vencimento data prevista para receber
     */
    public ContaReceber(Integer idPedido, String cliente, String descricao, BigDecimal valorTotal, LocalDate vencimento) {
        this.idPedido = idPedido;
        this.cliente = cliente;
        this.descricao = descricao;
        this.valorTotal = valorTotal;
        this.vencimento = vencimento;
    }

    /**
     * Monta a conta a receber de um pedido gravado, com os pagamentos que ele já tem (RF04).
     *
     * <p>Os pagamentos entram sem passar pelas regras de {@link #receber}, porque já foram aceitos
     * quando foram registrados. Se eles somarem mais que o total (a taxa de entrega é paga junto e
     * não entra no total dos itens), o saldo fica zero.</p>
     *
     * @param idPedido    o número do pedido, que também é o número da conta
     * @param cliente     o nome do cliente
     * @param descricao   o que é a conta
     * @param valorTotal  o total do pedido
     * @param vencimento  quando o saldo deve ser recebido: a data combinada da entrega ou da retirada
     * @param recebidos   os pagamentos do pedido, do mais antigo para o mais novo
     * @param cancelado   se o pedido foi cancelado
     * @return a conta, paga quando não sobra saldo e cancelada quando o pedido foi cancelado
     */
    public static ContaReceber doPedido(int idPedido, String cliente, String descricao, BigDecimal valorTotal,
                                        LocalDate vencimento, List<Recebimento> recebidos, boolean cancelado) {
        ContaReceber conta = new ContaReceber(idPedido, cliente, descricao, valorTotal, vencimento);
        conta.setId(idPedido);
        conta.recebimentos.addAll(recebidos);
        if (cancelado) {
            conta.situacao = SituacaoConta.CANCELADA;
            conta.motivoCancelamento = "Pedido cancelado";
        } else if (conta.getSaldo().signum() == 0) {
            conta.situacao = SituacaoConta.PAGA;
        }
        return conta;
    }

    /**
     * Registra um valor recebido.
     *
     * @param valor          quanto foi recebido, maior que zero e no máximo o saldo
     * @param data           dia do recebimento
     * @param formaPagamento como foi recebido
     * @throws RegraDeNegocioException se a conta não estiver pendente, se o valor for zero
     *                                 ou negativo, ou se for maior que o saldo
     */
    public void receber(BigDecimal valor, LocalDate data, String formaPagamento) {
        if (situacao != SituacaoConta.PENDENTE) {
            throw new RegraDeNegocioException(situacao == SituacaoConta.PAGA
                    ? "Esta conta já foi recebida por inteiro."
                    : "Esta conta foi cancelada e não pode receber valores.");
        }
        if (valor == null || valor.signum() <= 0) {
            throw new RegraDeNegocioException("O valor recebido deve ser maior que zero.");
        }
        BigDecimal saldo = getSaldo();
        if (valor.compareTo(saldo) > 0) {
            throw new RegraDeNegocioException("O valor recebido é maior que o saldo da conta ("
                    + saldo.toPlainString() + "). Confira o valor.");
        }
        recebimentos.add(new Recebimento(valor, data, formaPagamento));
        if (getSaldo().signum() == 0) {
            situacao = SituacaoConta.PAGA;
        }
    }

    /**
     * Cancela a conta (ex.: pedido cancelado antes de qualquer pagamento).
     *
     * @param motivo por que a conta está sendo cancelada
     * @throws RegraDeNegocioException se a conta não estiver pendente ou se já tiver algum valor recebido
     */
    public void cancelar(String motivo) {
        if (situacao != SituacaoConta.PENDENTE) {
            throw new RegraDeNegocioException("Só dá para cancelar uma conta pendente.");
        }
        if (!recebimentos.isEmpty()) {
            throw new RegraDeNegocioException("Esta conta já tem valor recebido e não pode ser cancelada. "
                    + "Devolva o valor ao cliente antes.");
        }
        situacao = SituacaoConta.CANCELADA;
        motivoCancelamento = motivo;
    }

    /**
     * Soma de tudo que já foi recebido.
     *
     * @return o valor recebido até agora
     */
    public BigDecimal getValorRecebido() {
        BigDecimal soma = BigDecimal.ZERO;
        for (Recebimento r : recebimentos) {
            soma = soma.add(r.valor());
        }
        return soma;
    }

    /**
     * Quanto ainda falta receber (RN04: total − recebido).
     *
     * @return o saldo; zero se a conta estiver cancelada
     */
    public BigDecimal getSaldo() {
        if (situacao == SituacaoConta.CANCELADA) {
            return BigDecimal.ZERO;
        }
        return valorTotal.subtract(getValorRecebido()).max(BigDecimal.ZERO);
    }

    /**
     * Diz se a conta está atrasada: pendente e com o vencimento antes de hoje.
     *
     * @param hoje a data de hoje
     * @return {@code true} se a conta estiver atrasada
     */
    public boolean estaAtrasada(LocalDate hoje) {
        return situacao == SituacaoConta.PENDENTE && vencimento.isBefore(hoje);
    }

    /**
     * A situação para mostrar na tela, com o atraso calculado.
     *
     * @param hoje a data de hoje
     * @return {@link SituacaoConta#ATRASADA} se estiver atrasada; senão, a situação guardada
     */
    public SituacaoConta situacaoEm(LocalDate hoje) {
        return estaAtrasada(hoje) ? SituacaoConta.ATRASADA : situacao;
    }

    /**
     * O último valor recebido.
     *
     * @return o último recebimento, ou {@code null} se nada foi recebido
     */
    public Recebimento getUltimoRecebimento() {
        return recebimentos.isEmpty() ? null : recebimentos.get(recebimentos.size() - 1);
    }

    /** @return o identificador da conta */
    public long getId() {
        return id;
    }

    /** @param id o identificador, definido pelo DAO ao salvar */
    public void setId(long id) {
        this.id = id;
    }

    /** @return o número do pedido que gerou a conta, ou {@code null} */
    public Integer getIdPedido() {
        return idPedido;
    }

    /** @return quem vai pagar */
    public String getCliente() {
        return cliente;
    }

    /** @return o que é a conta */
    public String getDescricao() {
        return descricao;
    }

    /** @return o valor total a receber */
    public BigDecimal getValorTotal() {
        return valorTotal;
    }

    /** @return a data prevista para receber */
    public LocalDate getVencimento() {
        return vencimento;
    }

    /** @return a situação guardada: pendente, paga ou cancelada */
    public SituacaoConta getSituacao() {
        return situacao;
    }

    /** @return os valores recebidos, em ordem (lista só para leitura) */
    public List<Recebimento> getRecebimentos() {
        return Collections.unmodifiableList(recebimentos);
    }

    /** @return por que foi cancelada, ou {@code null} */
    public String getMotivoCancelamento() {
        return motivoCancelamento;
    }
}

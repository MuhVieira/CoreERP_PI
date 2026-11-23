package coreerp.financeiro.model;

import coreerp.comum.RegraDeNegocioException;
import coreerp.financeiro.CategoriaDespesa;
import coreerp.financeiro.SituacaoConta;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Uma conta a pagar da loja (M08, RF03): fornecedor, aluguel, salário, imposto...
 *
 * <p>A situação só muda pelos métodos {@link #pagar} e {@link #cancelar}, que conferem
 * se a mudança é permitida. Uma conta nunca é apagada: lançamento errado é cancelado
 * com motivo, e continua na lista.</p>
 *
 * <p>As anotações do Hibernate entram quando o banco estiver ligado no servidor.</p>
 */
public class ContaPagar {

    private long id;
    private String descricao;
    private String favorecido;
    private CategoriaDespesa categoria;
    private BigDecimal valor;
    private LocalDate vencimento;
    private SituacaoConta situacao = SituacaoConta.PENDENTE;
    private LocalDate pagaEm;
    private String formaPagamento;
    private String comprovante;
    private String motivoCancelamento;

    /**
     * Cria uma conta pendente. Os dados são conferidos pelo {@code ContaPagarService}.
     *
     * @param descricao  o que é a conta
     * @param favorecido quem recebe o pagamento (pode ser {@code null})
     * @param categoria  categoria da despesa
     * @param valor      valor da conta
     * @param vencimento data de vencimento
     */
    public ContaPagar(String descricao, String favorecido, CategoriaDespesa categoria,
                      BigDecimal valor, LocalDate vencimento) {
        this.descricao = descricao;
        this.favorecido = favorecido;
        this.categoria = categoria;
        this.valor = valor;
        this.vencimento = vencimento;
    }

    /**
     * Marca a conta como paga.
     *
     * @param data           dia do pagamento
     * @param formaPagamento como foi paga, ex.: "Pix"
     * @throws RegraDeNegocioException se a conta já estiver paga ou cancelada
     */
    public void pagar(LocalDate data, String formaPagamento) {
        if (situacao != SituacaoConta.PENDENTE) {
            throw new RegraDeNegocioException("Esta conta já está " + textoDaSituacao() + ".");
        }
        this.situacao = SituacaoConta.PAGA;
        this.pagaEm = data;
        this.formaPagamento = formaPagamento;
    }

    /**
     * Cancela uma conta lançada errado.
     *
     * @param motivo por que a conta está sendo cancelada
     * @throws RegraDeNegocioException se a conta já estiver paga ou cancelada
     */
    public void cancelar(String motivo) {
        if (situacao != SituacaoConta.PENDENTE) {
            throw new RegraDeNegocioException("Só dá para cancelar uma conta pendente. Esta já está "
                    + textoDaSituacao() + ".");
        }
        this.situacao = SituacaoConta.CANCELADA;
        this.motivoCancelamento = motivo;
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

    private String textoDaSituacao() {
        return situacao == SituacaoConta.PAGA ? "paga" : "cancelada";
    }

    /** @return o identificador da conta */
    public long getId() {
        return id;
    }

    /** @param id o identificador, definido pelo DAO ao salvar */
    public void setId(long id) {
        this.id = id;
    }

    /** @return o que é a conta */
    public String getDescricao() {
        return descricao;
    }

    /** @return quem recebe o pagamento, ou {@code null} */
    public String getFavorecido() {
        return favorecido;
    }

    /** @return a categoria da despesa */
    public CategoriaDespesa getCategoria() {
        return categoria;
    }

    /** @return o valor da conta */
    public BigDecimal getValor() {
        return valor;
    }

    /** @return a data de vencimento */
    public LocalDate getVencimento() {
        return vencimento;
    }

    /** @return a situação guardada: pendente, paga ou cancelada */
    public SituacaoConta getSituacao() {
        return situacao;
    }

    /** @return a data do pagamento, ou {@code null} se não foi paga */
    public LocalDate getPagaEm() {
        return pagaEm;
    }

    /** @return como foi paga, ou {@code null} */
    public String getFormaPagamento() {
        return formaPagamento;
    }

    /** @return o nome do arquivo do comprovante, ou {@code null} */
    public String getComprovante() {
        return comprovante;
    }

    /** @param comprovante o nome do arquivo do comprovante */
    public void setComprovante(String comprovante) {
        this.comprovante = comprovante;
    }

    /** @return por que foi cancelada, ou {@code null} */
    public String getMotivoCancelamento() {
        return motivoCancelamento;
    }
}

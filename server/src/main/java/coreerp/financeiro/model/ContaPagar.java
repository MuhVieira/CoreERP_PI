package coreerp.financeiro.model;

import coreerp.comum.RegraDeNegocioException;
import coreerp.financeiro.CategoriaDespesa;
import coreerp.financeiro.SituacaoConta;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Uma conta a pagar da loja (M08, RF03): fornecedor, aluguel, salário, imposto...
 *
 * <p>A situação só muda pelos métodos {@link #pagar} e {@link #cancelar}, que conferem
 * se a mudança é permitida. Uma conta nunca é apagada: lançamento errado é cancelado
 * com motivo, e continua na lista.</p>
 *
 * <p>Gravada na tabela {@code despesa}: a descrição fica em {@code tipo_despesa}, e o setor e o
 * funcionário que lançou, obrigatórios no banco, são definidos pelo {@code ContaPagarService}.
 * A situação {@link SituacaoConta#ATRASADA} nunca é gravada: ela é calculada pela data.</p>
 */
@Entity
@Table(name = "despesa")
public class ContaPagar {

    /** Tamanho da coluna {@code tipo_despesa}, onde fica a descrição. */
    public static final int TAMANHO_DA_DESCRICAO = 50;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_despesa")
    private Integer id;

    @Column(name = "id_setor", nullable = false)
    private int idSetor;

    @Column(name = "id_funcionario", nullable = false)
    private int idFuncionario;

    @Column(name = "tipo_despesa", nullable = false, length = TAMANHO_DA_DESCRICAO)
    private String descricao;

    @Column(name = "favorecido", length = 120)
    private String favorecido;

    @Enumerated(EnumType.STRING)
    @Column(name = "categoria", length = 30)
    private CategoriaDespesa categoria;

    @Column(name = "valor_despesa", nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(name = "data_vencimento", nullable = false)
    private LocalDate vencimento;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_despesa", nullable = false, length = 20)
    private SituacaoConta situacao = SituacaoConta.PENDENTE;

    @Column(name = "data_pagamento")
    private LocalDate pagaEm;

    @Column(name = "forma_pagamento", length = 30)
    private String formaPagamento;

    @Column(name = "comprovante", length = 200)
    private String comprovante;

    @Column(name = "motivo_cancelamento", length = 200)
    private String motivoCancelamento;

    /** Construtor exigido pelo Hibernate. */
    protected ContaPagar() {
    }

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
        return id == null ? 0 : id;
    }

    /** @param id o identificador, definido pelo DAO ao salvar */
    public void setId(long id) {
        this.id = (int) id;
    }

    /**
     * Devolve o setor da despesa ({@code despesa.id_setor}).
     *
     * @return o identificador do setor
     */
    public int getIdSetor() {
        return idSetor;
    }

    /**
     * Devolve quem lançou a despesa ({@code despesa.id_funcionario}).
     *
     * @return o identificador do funcionário
     */
    public int getIdFuncionario() {
        return idFuncionario;
    }

    /**
     * Define o setor e quem lançou a despesa, obrigatórios no banco.
     *
     * @param idSetor       o setor da despesa
     * @param idFuncionario quem lançou
     */
    public void definirResponsaveis(int idSetor, int idFuncionario) {
        this.idSetor = idSetor;
        this.idFuncionario = idFuncionario;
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
        return categoria == null ? CategoriaDespesa.SEM_CATEGORIA : categoria;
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

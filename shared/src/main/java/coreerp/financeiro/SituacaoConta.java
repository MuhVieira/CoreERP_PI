package coreerp.financeiro;

/**
 * Situação de uma conta a pagar ou a receber (M08).
 *
 * <p>O servidor guarda só {@link #PENDENTE}, {@link #PAGA} e {@link #CANCELADA}.
 * {@link #ATRASADA} é calculada na hora de montar o DTO: uma conta pendente com o
 * vencimento antes de hoje.</p>
 */
public enum SituacaoConta {

    /** Ainda não foi paga (ou recebida) e o vencimento não passou. */
    PENDENTE,
    /** Ainda não foi paga (ou recebida) e o vencimento já passou. */
    ATRASADA,
    /** Paga (conta a pagar) ou recebida por inteiro (conta a receber). */
    PAGA,
    /** Lançamento errado, cancelado com motivo. Nada é apagado. */
    CANCELADA
}

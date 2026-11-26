package coreerp.financeiro;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Uma conta a pagar, do jeito que viaja pela rede até a tela (M08, RF03).
 *
 * @param id                 identificador da conta
 * @param descricao          o que é a conta, ex.: "Energia · outubro"
 * @param favorecido         quem recebe o pagamento, ex.: "Enel" (pode ser vazio)
 * @param categoria          categoria da despesa
 * @param valor              valor da conta
 * @param vencimento         data de vencimento
 * @param situacao           pendente, atrasada, paga ou cancelada
 * @param pagaEm             data do pagamento, ou {@code null} se não foi paga
 * @param formaPagamento     como foi paga (ex.: "Pix"), ou {@code null}
 * @param comprovante        nome do arquivo do comprovante, ou {@code null}
 * @param motivoCancelamento por que foi cancelada, ou {@code null}
 */
public record ContaPagarDTO(long id, String descricao, String favorecido, CategoriaDespesa categoria,
                            BigDecimal valor, LocalDate vencimento, SituacaoConta situacao,
                            LocalDate pagaEm, String formaPagamento, String comprovante,
                            String motivoCancelamento) implements Serializable {
}

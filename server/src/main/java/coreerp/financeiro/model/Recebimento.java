package coreerp.financeiro.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Um valor recebido numa conta a receber (ex.: o sinal de 50% e, depois, o saldo).
 *
 * @param valor          quanto foi recebido
 * @param data           dia em que foi recebido
 * @param formaPagamento como foi recebido, ex.: "Pix"
 */
public record Recebimento(BigDecimal valor, LocalDate data, String formaPagamento) {
}

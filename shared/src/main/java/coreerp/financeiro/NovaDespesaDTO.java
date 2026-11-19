package coreerp.financeiro;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * O que a tela manda para o servidor ao lançar uma despesa (botão "Lançar despesa").
 *
 * @param descricao   o que é a conta (obrigatório)
 * @param favorecido  quem recebe o pagamento (opcional)
 * @param categoria   categoria; {@code null} vira {@link CategoriaDespesa#SEM_CATEGORIA}
 * @param valor       valor da conta, maior que zero
 * @param vencimento  data de vencimento (obrigatório)
 * @param comprovante nome do arquivo do comprovante (opcional)
 */
public record NovaDespesaDTO(String descricao, String favorecido, CategoriaDespesa categoria,
                             BigDecimal valor, LocalDate vencimento, String comprovante) implements Serializable {
}

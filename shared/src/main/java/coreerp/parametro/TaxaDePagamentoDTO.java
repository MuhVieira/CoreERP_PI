package coreerp.parametro;

import coreerp.pagamento.FormaPagamento;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * A taxa de uma forma de pagamento que vale agora (D3), como a tela de Configurações mostra.
 *
 * @param forma      a forma de pagamento
 * @param percentual a taxa, de 0 a 100 (ex.: {@code 3.5} para 3,5%)
 */
public record TaxaDePagamentoDTO(FormaPagamento forma, BigDecimal percentual) implements Serializable {
}

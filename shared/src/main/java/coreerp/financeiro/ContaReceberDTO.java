package coreerp.financeiro;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Uma conta a receber, do jeito que viaja pela rede até a tela (M08, RF04).
 *
 * <p>Uma conta pode ser recebida em partes (sinal e depois o saldo). O {@code saldo}
 * é sempre {@code valorTotal − valorRecebido} (RN04).</p>
 *
 * @param id                  identificador da conta
 * @param idPedido            número do pedido que gerou a conta, ou {@code null} se não veio de um pedido
 * @param cliente             quem vai pagar, ex.: "Patrícia Oliveira"
 * @param descricao           o que é a conta, ex.: "Bolo de casamento"
 * @param valorTotal          valor total a receber
 * @param valorRecebido       quanto já foi recebido
 * @param saldo               quanto ainda falta receber
 * @param vencimento          data prevista para receber o saldo
 * @param situacao            pendente, atrasada, paga (recebida por inteiro) ou cancelada
 * @param ultimoRecebimento   data do último valor recebido, ou {@code null}
 * @param formaUltimoRecebimento como foi o último valor recebido (ex.: "Pix"), ou {@code null}
 */
public record ContaReceberDTO(long id, Integer idPedido, String cliente, String descricao,
                              BigDecimal valorTotal, BigDecimal valorRecebido, BigDecimal saldo,
                              LocalDate vencimento, SituacaoConta situacao,
                              LocalDate ultimoRecebimento, String formaUltimoRecebimento) implements Serializable {
}

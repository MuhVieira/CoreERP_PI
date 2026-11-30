package coreerp.fiscal;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Uma nota emitida para um pedido (RF21).
 *
 * @param idPedido   o pedido
 * @param numero     o número da nota
 * @param chave      a chave de acesso de 44 dígitos
 * @param emitidaEm  quando foi autorizada
 */
public record NotaFiscalDTO(int idPedido, String numero, String chave, LocalDateTime emitidaEm) implements Serializable {
}

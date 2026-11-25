package coreerp.pedido.service;

import coreerp.usuario.Papel;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Registro de um pedido concluído com saldo devedor, autorizado por um usuário Administrativo
 * (RN04, CT10).
 *
 * @param idPedido      o pedido concluído
 * @param saldoDevedor  quanto o cliente ainda devia na conclusão
 * @param usuario       o login de quem autorizou
 * @param papel         o papel de quem autorizou
 * @param justificativa o motivo da exceção
 * @param dataHora      quando a exceção foi registrada
 */
public record ExcecaoDeSaldo(int idPedido, BigDecimal saldoDevedor, String usuario, Papel papel,
                             String justificativa, LocalDateTime dataHora) {
}

package org.example.provisorio;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Registro de uma saída de insumo do estoque (versão provisória).
 *
 * @param idInsumo   o insumo que saiu do estoque
 * @param quantidade a quantidade que saiu, na unidade de medida do insumo
 * @param motivo     por que o insumo saiu
 * @param idPedido   o pedido que causou a saída
 * @param dataHora   quando a saída foi registrada
 */
public record MovimentacaoEstoque(int idInsumo, BigDecimal quantidade, MotivoMovimentacao motivo,
                                  int idPedido, LocalDateTime dataHora) {
}
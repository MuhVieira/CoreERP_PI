package org.example.provisorio;

import java.math.BigDecimal;
import java.util.List;

/**
 * Contrato provisório do estoque de insumos: o que a parte de produtos precisa
 * da parte de insumos para baixar o estoque pela ficha técnica.
 *
 * Quando a parte de insumos for entregue este pacote é apagado.
 */
public interface EstoqueInsumoService {

    /**
     * Busca um insumo pelo identificador, com a quantidade atual em estoque.
     *
     * @param idInsumo o identificador do insumo
     * @return o insumo encontrado, ou {@code null} se não existir
     */
    Insumo buscarInsumo(int idInsumo);

    /**
     * Desconta uma quantidade do estoque de um insumo e registra a movimentação.
     *
     * O estoque pode ficar negativo: pela RN10, a falta de insumo gera um alerta
     * e pede confirmação, mas não bloqueia a produção.
     *
     * @param idInsumo   o identificador do insumo
     * @param quantidade a quantidade a descontar, na unidade de medida do insumo
     * @param motivo     por que o insumo está saindo
     * @param idPedido   o pedido que causou a saída
     * @throws IllegalArgumentException se o insumo não existir ou se a quantidade não for maior que zero
     */
    void registrarSaida(int idInsumo, BigDecimal quantidade, MotivoMovimentacao motivo, int idPedido);

    /**
     * Lista as saídas de estoque registradas para um pedido.
     *
     * @param idPedido o identificador do pedido
     * @return as movimentações do pedido, na ordem em que foram registradas
     */
    List<MovimentacaoEstoque> listarSaidasDoPedido(int idPedido);

    /**
     * Marca como perda todas as saídas de produção de um pedido, sem mexer no
     * estoque (os insumos já saíram na produção). Usado quando um pedido é
     * cancelado depois de entrar em produção (RN08).
     *
     * @param idPedido o identificador do pedido cancelado
     */
    void reclassificarComoPerda(int idPedido);
}

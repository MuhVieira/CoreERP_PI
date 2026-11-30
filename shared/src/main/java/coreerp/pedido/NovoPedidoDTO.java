package coreerp.pedido;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Um pedido novo, como a tela de novo pedido monta (UC27).
 *
 * @param idCliente    o identificador do cliente cadastrado (M04)
 * @param tipo         balcão ou encomenda
 * @param formaEntrega retirada ou entrega
 * @param idEndereco   um dos endereços do cliente, na entrega; na retirada é ignorado
 *                     (use {@code 0})
 * @param dataHoraEntrega a data e a hora combinadas para a entrega ou a retirada (RF01); obrigatória
 *                     na encomenda, e {@code null} no balcão vale a hora do registro
 * @param observacoes  as observações do pedido, ou {@code null}
 * @param itens        os itens, com pelo menos um
 */
public record NovoPedidoDTO(int idCliente, TipoPedido tipo, FormaEntrega formaEntrega, int idEndereco,
                            LocalDateTime dataHoraEntrega, String observacoes, List<NovoItemDTO> itens) implements Serializable {

    /**
     * Guarda uma cópia que não pode ser alterada da lista de itens.
     *
     * @throws NullPointerException se algum item da lista for {@code null}
     */
    public NovoPedidoDTO {
        itens = itens == null ? List.of() : List.copyOf(itens);
    }
}

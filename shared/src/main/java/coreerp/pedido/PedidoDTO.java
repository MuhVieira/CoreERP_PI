package coreerp.pedido;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Um pedido já registrado (M05), como as telas de pedidos e a Cozinha mostram.
 *
 * <p>Os valores são calculados pelo servidor a cada consulta: o total pelos itens, a taxa de entrega
 * pela saída registrada (M07), o pago pelos pagamentos registrados (M06) e o sinal mínimo pelos
 * parâmetros atuais (RN02, RF14). A estação
 * só mostra; quem confere as regras é o servidor, nas chamadas do {@link PedidoRemoto}.</p>
 *
 * @param id            o número do pedido
 * @param idCliente     o identificador do cliente
 * @param cliente       o nome do cliente
 * @param telefone      o primeiro telefone do cliente, ou {@code null} se ele não tiver
 * @param dataHora      quando o pedido foi registrado
 * @param dataHoraEntrega a data e a hora combinadas para a entrega ou a retirada (RF01), ou {@code null}
 *                      nos pedidos gravados antes dessa informação existir
 * @param tipo          balcão ou encomenda
 * @param formaEntrega  retirada ou entrega
 * @param status        a etapa atual do pedido
 * @param endereco      o endereço de entrega por extenso, ou {@code null} na retirada
 * @param bairro        o bairro da entrega, ou {@code null} na retirada
 * @param observacoes   as observações do pedido, ou {@code null} se não houver
 * @param itens         os itens, na ordem do produto
 * @param total         a soma dos subtotais dos itens
 * @param taxaDeEntrega a taxa de entrega cobrada do cliente (RF08); {@code 0.00} antes da saída e na retirada
 * @param totalPago     a soma dos pagamentos registrados
 * @param saldoDevedor  o total mais a taxa de entrega, menos o pago (RN04); {@code 0.00} se o pedido
 *                      estiver quitado ou cancelado
 * @param sinalMinimo   quanto precisa estar pago para o pedido ir à cozinha; {@code 0.00} quando
 *                      o pedido não é grande encomenda ou está cancelado
 */
public record PedidoDTO(int id, int idCliente, String cliente, String telefone, LocalDateTime dataHora,
                        LocalDateTime dataHoraEntrega, TipoPedido tipo, FormaEntrega formaEntrega, StatusPedido status, String endereco,
                        String bairro, String observacoes, List<ItemPedidoDTO> itens, BigDecimal total,
                        BigDecimal taxaDeEntrega, BigDecimal totalPago, BigDecimal saldoDevedor, BigDecimal sinalMinimo)
        implements Serializable {

    /**
     * Guarda uma cópia que não pode ser alterada da lista de itens. A taxa de entrega vazia vale zero.
     */
    public PedidoDTO {
        itens = itens == null ? List.of() : List.copyOf(itens);
        taxaDeEntrega = taxaDeEntrega == null ? BigDecimal.ZERO.setScale(2) : taxaDeEntrega;
    }

    /**
     * Cria o pedido sem taxa de entrega, como antes da taxa entrar no saldo devedor.
     *
     * @param id            o número do pedido
     * @param idCliente     o identificador do cliente
     * @param cliente       o nome do cliente
     * @param telefone      o primeiro telefone do cliente, ou {@code null}
     * @param dataHora      quando o pedido foi registrado
     * @param dataHoraEntrega a data e a hora combinadas, ou {@code null}
     * @param tipo          balcão ou encomenda
     * @param formaEntrega  retirada ou entrega
     * @param status        a etapa atual do pedido
     * @param endereco      o endereço de entrega por extenso, ou {@code null}
     * @param bairro        o bairro da entrega, ou {@code null}
     * @param observacoes   as observações do pedido, ou {@code null}
     * @param itens         os itens
     * @param total         a soma dos subtotais dos itens
     * @param totalPago     a soma dos pagamentos registrados
     * @param saldoDevedor  o total menos o pago
     * @param sinalMinimo   quanto precisa estar pago para o pedido ir à cozinha
     */
    public PedidoDTO(int id, int idCliente, String cliente, String telefone, LocalDateTime dataHora,
                     LocalDateTime dataHoraEntrega, TipoPedido tipo, FormaEntrega formaEntrega, StatusPedido status,
                     String endereco, String bairro, String observacoes, List<ItemPedidoDTO> itens, BigDecimal total,
                     BigDecimal totalPago, BigDecimal saldoDevedor, BigDecimal sinalMinimo) {
        this(id, idCliente, cliente, telefone, dataHora, dataHoraEntrega, tipo, formaEntrega, status, endereco, bairro,
                observacoes, itens, total, null, totalPago, saldoDevedor, sinalMinimo);
    }
}

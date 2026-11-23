package coreerp.pedido.enums;

/**
 * Como o pedido chega ao cliente.
 */
public enum FormaEntrega {
    /** O cliente busca o pedido na loja, sem endereço de entrega. */
    RETIRADA,
    /** A loja leva o pedido até o endereço informado pelo cliente. */
    ENTREGA;
}

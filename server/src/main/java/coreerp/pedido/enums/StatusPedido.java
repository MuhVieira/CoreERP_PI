package coreerp.pedido.enums;

/**
 * Etapas do ciclo de vida de um pedido (fluxo de status da seção 5.5 do escopo).
 *
 * <p>Todo pedido começa em {@link #AGUARDANDO_PAGAMENTO}. As mudanças permitidas
 * são conferidas por {@link #podeIrPara(StatusPedido)}, e {@link #CONCLUIDO} e
 * {@link #CANCELADO} são finais.</p>
 */
public enum StatusPedido {
    /** Pedido registrado, esperando o pagamento do sinal. */
    AGUARDANDO_PAGAMENTO,
    /** Pagamento aprovado e pedido sendo produzido na cozinha. */
    EM_PRODUCAO,
    /** Produção terminada, esperando a retirada ou a saída para entrega. */
    PRONTO,
    /** Pedido a caminho do endereço do cliente. */
    EM_ROTA,
    /** Pedido entregue ao cliente. Status final. */
    CONCLUIDO,
    /** Pedido cancelado antes de ser concluído. Status final. */
    CANCELADO;

    /**
     * Diz se o pedido pode passar deste status para o status de destino.
     *
     * <p>Transições permitidas:</p>
     * <ul>
     *   <li>{@code AGUARDANDO_PAGAMENTO} para {@code EM_PRODUCAO} ou {@code CANCELADO};</li>
     *   <li>{@code EM_PRODUCAO} para {@code PRONTO} ou {@code CANCELADO};</li>
     *   <li>{@code PRONTO} para {@code EM_ROTA}, {@code CONCLUIDO} (retirada na loja, sem passar por
     *       {@code EM_ROTA}) ou {@code CANCELADO};</li>
     *   <li>{@code EM_ROTA} para {@code CONCLUIDO} ou {@code CANCELADO};</li>
     *   <li>{@code CONCLUIDO} e {@code CANCELADO} não vão para nenhum outro status.</li>
     * </ul>
     *
     * @param destino o status para o qual se quer levar o pedido
     * @return {@code true} se a transição é permitida, {@code false} caso contrário
     */
    public boolean podeIrPara(StatusPedido destino) {
        return switch (this) {
            case AGUARDANDO_PAGAMENTO -> destino == EM_PRODUCAO || destino == CANCELADO;
            case EM_PRODUCAO -> destino == PRONTO || destino == CANCELADO;
            case PRONTO -> destino == EM_ROTA || destino == CONCLUIDO || destino == CANCELADO;
            case EM_ROTA -> destino == CONCLUIDO || destino == CANCELADO;
            case CONCLUIDO, CANCELADO -> false;
        };
    }

    /**
     * Diz se este status encerra o pedido, sem permitir nenhuma outra mudança.
     *
     * @return {@code true} para {@code CONCLUIDO} e {@code CANCELADO}, {@code false} para os demais
     */
    public boolean isFinal() {
        return switch (this) {
            case CONCLUIDO, CANCELADO -> true;
            default -> false;
        };
    }
}

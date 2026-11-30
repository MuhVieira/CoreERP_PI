package coreerp.pedido;

import coreerp.visual.SeloStatus;

/**
 * Como cada status do pedido aparece na tela (texto e cor do selo).
 *
 * <p>Os nomes são os mesmos do {@link StatusPedido} do {@code shared}, e {@link #de(StatusPedido)}
 * converte o status que vem do servidor. O texto e a cor ficam aqui, na estação, porque o
 * {@code shared} não conhece a parte visual.</p>
 */
public enum StatusExibicao {

    /** Esperando o sinal (grande encomenda) ou o pagamento. */
    AGUARDANDO_PAGAMENTO("Aguardando pagamento", SeloStatus.Tom.AMBAR),
    /** Na cozinha. */
    EM_PRODUCAO("Em produção", SeloStatus.Tom.AZUL),
    /** Pronto, esperando sair. */
    PRONTO("Pronto", SeloStatus.Tom.ROXO),
    /** Saiu para entrega (ou aguardando retirada no balcão). */
    EM_ROTA("Em rota", SeloStatus.Tom.CIANO),
    /** Entregue e pago. */
    CONCLUIDO("Concluído", SeloStatus.Tom.VERDE),
    /** Cancelado, sempre com motivo. */
    CANCELADO("Cancelado", SeloStatus.Tom.VERMELHO);

    private final String texto;
    private final SeloStatus.Tom tom;

    StatusExibicao(String texto, SeloStatus.Tom tom) {
        this.texto = texto;
        this.tom = tom;
    }

    /**
     * Converte o status que vem no {@code PedidoDTO}.
     *
     * @param status o status do pedido
     * @return como esse status aparece na tela
     */
    public static StatusExibicao de(StatusPedido status) {
        return valueOf(status.name());
    }

    /**
     * Texto do status.
     *
     * @return o texto para o selo
     */
    public String getTexto() {
        return texto;
    }

    /**
     * Cor do status.
     *
     * @return o tom do selo
     */
    public SeloStatus.Tom getTom() {
        return tom;
    }
}

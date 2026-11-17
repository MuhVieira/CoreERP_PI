package org.example.pedido;

import org.example.visual.SeloStatus;

/**
 * Como cada status do pedido aparece na tela (texto e cor do selo).
 *
 * <p>Os nomes são os mesmos do {@code StatusPedido} que a Dupla 1 criou
 * ({@code AGUARDANDO_PAGAMENTO}, {@code EM_PRODUCAO}...). Quando o {@code StatusPedido}
 * for para o módulo {@code shared}, esta classe pode virar só um método de lá.</p>
 */
public enum StatusExibicao {

    /** Esperando o sinal ou a aprovação. */
    AGUARDANDO_PAGAMENTO("Aguardando aprovação", SeloStatus.Tom.AMBAR),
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

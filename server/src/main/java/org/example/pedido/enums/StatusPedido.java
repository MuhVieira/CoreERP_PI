package org.example.pedido.enums;

public enum StatusPedido {
    AGUARDANDO_PAGAMENTO,
    EM_PRODUCAO,
    PRONTO,
    EM_ROTA,
    CONCLUIDO,
    CANCELADO;

    public boolean podeIrPara(StatusPedido destino) {
        return switch (this) {
            case AGUARDANDO_PAGAMENTO -> destino == EM_PRODUCAO || destino == CANCELADO;
            case EM_PRODUCAO -> destino == PRONTO || destino == CANCELADO;
            case PRONTO -> destino == EM_ROTA || destino == CONCLUIDO || destino == CANCELADO;
            case EM_ROTA -> destino == CONCLUIDO || destino == CANCELADO;
            case CONCLUIDO, CANCELADO -> false;
        };
    }

    public boolean isFinal() {
        return switch (this) {
            case CONCLUIDO, CANCELADO -> true;
            default -> false;
        };
    }
}

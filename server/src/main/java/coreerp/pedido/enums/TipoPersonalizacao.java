package coreerp.pedido.enums;

/**
 * O que a personalização faz com um ingrediente do produto (RN07).
 */
public enum TipoPersonalizacao {
    /** Acrescenta o ingrediente ao produto, com o preço adicional da personalização. */
    ADICIONAR,
    /** Tira o ingrediente do produto. O preço adicional é informado por quem cria a personalização e vale zero por padrão. */
    REMOVER
}

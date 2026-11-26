package coreerp.pedido.model;

import coreerp.pedido.enums.TipoPedido;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Converte o {@link TipoPedido} para o texto da coluna {@code pedido.tipo_pedido} e de volta.
 *
 * <p>Fizemos um conversor, em vez do {@code @Enumerated} direto, porque o banco e o Java usam
 * nomes diferentes para a venda feita na hora: os dados do {@code 03_dados.sql} gravam
 * {@code PRONTA_ENTREGA}, e o Java chama de {@link TipoPedido#BALCAO}. A coluna não tem
 * {@code CHECK}, então o {@code BALCAO} também é aceito na leitura.</p>
 */
@Converter
public class TipoPedidoNoBanco implements AttributeConverter<TipoPedido, String> {

    private static final String PRONTA_ENTREGA = "PRONTA_ENTREGA";

    /** Cria o conversor. Quem chama é o Hibernate, por causa do {@code @Convert} no {@link Pedido}. */
    public TipoPedidoNoBanco() {
    }

    /**
     * Transforma o tipo do pedido no texto gravado no banco.
     *
     * @param tipo o tipo do pedido
     * @return {@code "PRONTA_ENTREGA"} para o balcão, {@code "ENCOMENDA"} para a encomenda, ou
     *         {@code null} se não houver tipo
     */
    @Override
    public String convertToDatabaseColumn(TipoPedido tipo) {
        if (tipo == null) {
            return null;
        }
        return tipo == TipoPedido.BALCAO ? PRONTA_ENTREGA : tipo.name();
    }

    /**
     * Lê o texto do banco como um tipo de pedido.
     *
     * @param valor o texto da coluna {@code tipo_pedido}
     * @return o tipo correspondente, ou {@code null} se a coluna estiver vazia
     * @throws IllegalStateException se o texto não for um tipo de pedido conhecido
     */
    @Override
    public TipoPedido convertToEntityAttribute(String valor) {
        if (valor == null) {
            return null;
        }
        String texto = valor.trim();
        if (texto.equals(PRONTA_ENTREGA)) {
            return TipoPedido.BALCAO;
        }
        for (TipoPedido tipo : TipoPedido.values()) {
            if (tipo.name().equals(texto)) {
                return tipo;
            }
        }
        throw new IllegalStateException("O tipo de pedido \"" + valor + "\" gravado no banco não é "
                + PRONTA_ENTREGA + " nem um dos tipos do sistema.");
    }
}

package coreerp.pedido;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Uma personalização de um item de pedido já registrado (RN07): ingrediente acrescentado, com o
 * preço cobrado em cada unidade, ou tirado da ficha técnica, sem custo.
 *
 * @param adiciona       {@code true} se o ingrediente foi acrescentado; {@code false} se foi tirado
 * @param insumo         o nome do ingrediente
 * @param precoAdicional quanto a personalização somou ao preço de cada unidade (zero ao tirar)
 */
public record PersonalizacaoDTO(boolean adiciona, String insumo, BigDecimal precoAdicional) implements Serializable {

    /**
     * Descreve a personalização para a cozinha.
     *
     * @return "com" ou "sem" e o ingrediente, ex.: {@code "com Morango"}, {@code "sem Ovos"}
     */
    public String descrever() {
        return (adiciona ? "com " : "sem ") + insumo;
    }
}

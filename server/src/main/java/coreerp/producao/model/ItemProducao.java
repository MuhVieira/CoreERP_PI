package coreerp.producao.model;

import coreerp.produto.model.ItemReceita;
import coreerp.produto.model.Produto;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Um produto e quantas unidades dele serão produzidas num pedido.
 *
 * É o formato em que a parte de pedidos informa o que vai ser produzido:
 * cada item do pedido vira um {@code ItemProducao}, com as personalizações (RN07) como variação no
 * consumo de cada insumo por unidade: positiva para o ingrediente acrescentado e negativa para o
 * tirado da ficha técnica.
 *
 * @param produto    o produto a produzir
 * @param quantidade quantas unidades do produto
 * @param variacoes  quanto as personalizações mudam o consumo de cada insumo (pelo identificador),
 *                   por unidade do produto
 */
public record ItemProducao(Produto produto, int quantidade, Map<Integer, BigDecimal> variacoes) {

    /**
     * Garante um mapa de variações que não muda depois.
     */
    public ItemProducao {
        variacoes = variacoes == null ? Map.of() : Map.copyOf(variacoes);
    }

    /**
     * Item sem personalização: consome só a ficha técnica.
     *
     * @param produto    o produto a produzir
     * @param quantidade quantas unidades do produto
     */
    public ItemProducao(Produto produto, int quantidade) {
        this(produto, quantidade, Map.of());
    }

    /**
     * Quanto o item consome de cada insumo: a ficha técnica mais as variações, vezes a quantidade.
     * O insumo que a personalização tira por inteiro não aparece.
     *
     * @return o consumo de cada insumo pelo identificador, só os maiores que zero
     */
    public Map<Integer, BigDecimal> consumoPorInsumo() {
        BigDecimal unidades = BigDecimal.valueOf(quantidade);
        Map<Integer, BigDecimal> consumo = new LinkedHashMap<>();
        for (ItemReceita itemReceita : produto.getItensReceita()) {
            consumo.merge(itemReceita.getInsumo().getIdInsumo(), itemReceita.getQuantidadeUtilizada(), BigDecimal::add);
        }
        variacoes.forEach((idInsumo, variacao) -> consumo.merge(idInsumo, variacao, BigDecimal::add));
        consumo.values().removeIf(v -> v.signum() <= 0);
        consumo.replaceAll((idInsumo, porUnidade) -> porUnidade.multiply(unidades));
        return consumo;
    }
}

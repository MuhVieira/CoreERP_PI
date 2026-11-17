package org.example.producao.model;

import org.example.produto.model.Produto;

/**
 * Um produto e quantas unidades dele serão produzidas num pedido.
 *
 * É o formato em que a parte de pedidos informa o que vai ser produzido:
 * cada item do pedido vira um {@code ItemProducao}.
 *
 * @param produto    o produto a produzir
 * @param quantidade quantas unidades do produto
 */
public record ItemProducao(Produto produto, int quantidade) {
}

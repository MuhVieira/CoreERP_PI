package coreerp.pedido;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * Um item de um pedido já registrado, como as telas de pedidos e a Cozinha mostram.
 *
 * @param idProduto     o identificador do produto
 * @param produto       o nome do produto, ex.: "Bolo de cenoura"
 * @param quantidade    quantas unidades
 * @param precoUnitario o preço de uma unidade no momento da venda, já com os adicionais
 * @param subtotal      o preço unitário vezes a quantidade, com 2 casas
 * @param observacao    as restrições do item em texto livre, ex.: "sem lactose", ou {@code null}
 *                      se não houver
 * @param personalizacoes os ingredientes acrescentados e tirados (RN07), na ordem do registro
 */
public record ItemPedidoDTO(int idProduto, String produto, int quantidade, BigDecimal precoUnitario,
                            BigDecimal subtotal, String observacao, List<PersonalizacaoDTO> personalizacoes)
        implements Serializable {

    /**
     * Garante uma lista que não muda depois, vazia quando não vier.
     */
    public ItemPedidoDTO {
        personalizacoes = personalizacoes == null ? List.of() : List.copyOf(personalizacoes);
    }

    /**
     * Item sem personalização.
     *
     * @param idProduto     o identificador do produto
     * @param produto       o nome do produto
     * @param quantidade    quantas unidades
     * @param precoUnitario o preço de uma unidade no momento da venda
     * @param subtotal      o preço unitário vezes a quantidade
     * @param observacao    as restrições do item, ou {@code null}
     */
    public ItemPedidoDTO(int idProduto, String produto, int quantidade, BigDecimal precoUnitario,
                         BigDecimal subtotal, String observacao) {
        this(idProduto, produto, quantidade, precoUnitario, subtotal, observacao, List.of());
    }

    /**
     * As personalizações em uma linha, para a cozinha e a comanda.
     *
     * @return ex.: {@code "com Morango, sem Ovos"}, ou {@code null} se o item não tiver personalização
     */
    public String personalizacaoEmTexto() {
        if (personalizacoes.isEmpty()) {
            return null;
        }
        return String.join(", ", personalizacoes.stream().map(PersonalizacaoDTO::descrever).toList());
    }
}

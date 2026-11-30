package coreerp.compras;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * A lista de compras calculada pelo servidor (RF13).
 *
 * @param calculadaEm quando o servidor fez as contas
 * @param pedidos     quantos pedidos em aberto entraram na conta
 * @param itens       os insumos a comprar, primeiro os em ruptura e depois pelo nome
 */
public record ListaDeComprasDTO(LocalDateTime calculadaEm, int pedidos, List<ItemDeCompraDTO> itens)
        implements Serializable {

    /**
     * Guarda uma cópia da lista, para ela não mudar depois de montada.
     */
    public ListaDeComprasDTO {
        itens = List.copyOf(itens);
    }

    /**
     * Quantos insumos estão em ruptura.
     *
     * @return a quantidade de itens com saldo previsto negativo
     */
    public long emRuptura() {
        return itens.stream().filter(ItemDeCompraDTO::ruptura).count();
    }
}

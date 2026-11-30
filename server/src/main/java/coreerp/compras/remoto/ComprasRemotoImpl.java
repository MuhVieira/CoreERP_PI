package coreerp.compras.remoto;

import coreerp.compras.ComprasRemoto;
import coreerp.compras.ListaDeComprasDTO;
import coreerp.compras.service.ListaDeComprasService;

/**
 * A lista de compras pela rede (implementa o {@link ComprasRemoto} do {@code shared}).
 */
public class ComprasRemotoImpl implements ComprasRemoto {

    private final ListaDeComprasService compras;

    /**
     * Cria a implementação.
     *
     * @param compras o cálculo da lista de compras
     */
    public ComprasRemotoImpl(ListaDeComprasService compras) {
        this.compras = compras;
    }

    @Override
    public ListaDeComprasDTO listaDeCompras() {
        return compras.calcular();
    }
}

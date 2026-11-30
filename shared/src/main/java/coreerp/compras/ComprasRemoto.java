package coreerp.compras;

import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * Contrato da lista de compras (RF13) para as estações, implementado no servidor.
 *
 * <p>Ainda sem a data-limite de cada compra: o banco não guarda a data de entrega do pedido nem o
 * prazo de reposição do fornecedor. Por enquanto a lista diz o que comprar e o que já falta para
 * os pedidos em aberto.</p>
 */
public interface ComprasRemoto extends Remote {

    /**
     * Calcula a lista de compras com os pedidos em aberto, as fichas técnicas e o estoque de agora.
     *
     * @return os insumos a comprar
     * @throws RemoteException se a estação não conseguir falar com o servidor (rede)
     */
    ListaDeComprasDTO listaDeCompras() throws RemoteException;
}

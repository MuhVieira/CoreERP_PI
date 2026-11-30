package coreerp.produto;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * Contrato dos produtos (M03) para as estações, implementado no servidor.
 *
 * <p>Por enquanto só leitura: a tela de novo pedido escolhe os itens por aqui e a tela de
 * produtos mostra o catálogo com o custo pela ficha técnica. O preço que vale no pedido é o que
 * o servidor lê no registro, não o que a estação mostrou.</p>
 */
public interface ProdutoRemoto extends Remote {

    /**
     * Lista os produtos cadastrados, em ordem alfabética.
     *
     * @return os produtos, ou uma lista vazia
     * @throws RemoteException se a estação não conseguir falar com o servidor (rede)
     */
    List<ProdutoDTO> listarProdutos() throws RemoteException;

    /**
     * A ficha técnica de um produto, do insumo que mais pesa no custo para o que menos pesa.
     *
     * @param idProduto o produto
     * @return os insumos da ficha
     * @throws RemoteException se a rede falhar; uma {@link coreerp.comum.RegraDeNegocioException}
     *                         avisa se o produto não existir
     */
    List<ItemDaFichaDTO> fichaTecnica(int idProduto) throws RemoteException;
}

package coreerp.pagamento;

import coreerp.comum.RegraDeNegocioException;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * Contrato dos pagamentos dos pedidos (M06), usado pela tela do pedido e implementado no
 * servidor.
 *
 * <p>Pagamento registrado não é alterado nem apagado (RN04, RN11): por isso o contrato só tem
 * registrar e listar. O total pago, o saldo e o sinal mínimo de cada pedido vêm no
 * {@code PedidoDTO}, do {@code PedidoRemoto}.</p>
 */
public interface PagamentoRemoto extends Remote {

    /**
     * Registra um pagamento recebido (RF06, RN11), com a taxa da forma de pagamento.
     *
     * @param novo o pagamento montado na tela
     * @return o pagamento gravado, com o identificador, a taxa e o valor líquido
     * @throws RegraDeNegocioException se algum dado faltar ou for inválido, se a data for futura, se
     *                                 o pedido não existir, estiver cancelado, concluído ou quitado,
     *                                 se o valor passar do saldo ou se o tipo não combinar com o
     *                                 valor (a mensagem diz qual)
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    PagamentoDTO registrar(NovoPagamentoDTO novo) throws RemoteException;

    /**
     * Lista os pagamentos de um pedido, para o histórico da tela do pedido.
     *
     * @param idPedido o número do pedido
     * @return os pagamentos, do mais antigo para o mais novo, ou uma lista vazia
     * @throws RemoteException se a estação não conseguir falar com o servidor (rede)
     */
    List<PagamentoDTO> listarDoPedido(int idPedido) throws RemoteException;
}

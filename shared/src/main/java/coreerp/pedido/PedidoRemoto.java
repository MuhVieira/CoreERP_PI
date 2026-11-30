package coreerp.pedido;

import coreerp.comum.RegraDeNegocioException;

import java.math.BigDecimal;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * Contrato dos pedidos (M05), usado pelas telas de pedidos e pela Cozinha e implementado no
 * servidor.
 *
 * <p>Cobre o ciclo de vida da seção 5.5 do escopo: registrar (UC27), liberar para a cozinha
 * (UC37), marcar como pronto, sair para entrega, concluir (UC33) e cancelar. As regras ficam no
 * servidor; quando uma delas impede a chamada, chega uma {@link RegraDeNegocioException} com a
 * mensagem para mostrar ao operador.</p>
 *
 * <p>As chamadas que mudam o pedido não devolvem o pedido: depois delas, a tela busca de novo
 * com {@link #buscar(int)} ou com as listas.</p>
 */
public interface PedidoRemoto extends Remote {

    /**
     * Lista todos os pedidos, do mais antigo para o mais novo.
     *
     * @return os pedidos, ou uma lista vazia
     * @throws RemoteException se a estação não conseguir falar com o servidor (rede)
     */
    List<PedidoDTO> listarPedidos() throws RemoteException;

    /**
     * Lista os pedidos que estão num status, do mais antigo para o mais novo. A Cozinha usa
     * {@link StatusPedido#EM_PRODUCAO}.
     *
     * @param status o status procurado
     * @return os pedidos nesse status, ou uma lista vazia
     * @throws RegraDeNegocioException se o status não for informado
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    List<PedidoDTO> listarPorStatus(StatusPedido status) throws RemoteException;

    /**
     * Busca um pedido.
     *
     * @param idPedido o número do pedido
     * @return o pedido, com os itens e os valores atuais
     * @throws RegraDeNegocioException se o pedido não existir
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    PedidoDTO buscar(int idPedido) throws RemoteException;

    /**
     * Registra um pedido novo (UC27), em {@link StatusPedido#AGUARDANDO_PAGAMENTO}. O preço de cada
     * item é o do produto cadastrado no momento do registro.
     *
     * @param novo o pedido montado na tela
     * @return o pedido gravado, já com o número
     * @throws RegraDeNegocioException se faltar algum dado, se o cliente, o endereço ou algum produto
     *                                 não existir, ou se alguma regra do pedido não for atendida (a
     *                                 mensagem diz qual)
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    PedidoDTO registrar(NovoPedidoDTO novo) throws RemoteException;

    /**
     * Lista os insumos que faltam para produzir o pedido (RN10), sem mexer no estoque. A tela
     * chama antes de {@link #liberarParaProducao(int, long, boolean)} para mostrar o alerta.
     *
     * @param idPedido o número do pedido
     * @return os insumos que faltam, ou uma lista vazia se o estoque for suficiente
     * @throws RegraDeNegocioException se o pedido não existir
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    List<FaltaInsumoDTO> verificarFaltas(int idPedido) throws RemoteException;

    /**
     * Libera o pedido para a cozinha (UC37): confere o sinal (RN02), baixa o estoque (RN03) e muda
     * o status para {@link StatusPedido#EM_PRODUCAO}.
     *
     * @param idPedido                o número do pedido
     * @param idQuemFaz quem está logado ({@code UsuarioDTO.id()}), que fica no log de auditoria (RF18)
     * @param confirmouFaltaDeEstoque {@code true} se o operador confirmou o alerta de estoque
     *                                insuficiente (RN10)
     * @throws RegraDeNegocioException se o pedido não existir, não estiver aguardando pagamento, se
     *                                 faltar o sinal ou se faltar estoque sem a confirmação
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    void liberarParaProducao(int idPedido, long idQuemFaz, boolean confirmouFaltaDeEstoque) throws RemoteException;

    /**
     * Marca que a cozinha terminou o pedido ({@link StatusPedido#PRONTO}).
     *
     * @param idPedido o número do pedido
     * @param idQuemFaz quem está logado ({@code UsuarioDTO.id()}), que fica no log de auditoria (RF18)
     * @throws RegraDeNegocioException se o pedido não existir ou não estiver em produção
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    void marcarComoPronto(int idPedido, long idQuemFaz) throws RemoteException;

    /**
     * Registra que o pedido saiu para entrega ({@link StatusPedido#EM_ROTA}).
     *
     * @param idPedido o número do pedido
     * @param idQuemFaz quem está logado ({@code UsuarioDTO.id()}), que fica no log de auditoria (RF18)
     * @throws RegraDeNegocioException se o pedido não existir, for de retirada ou não estiver pronto
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    void sairParaEntrega(int idPedido, long idQuemFaz) throws RemoteException;

    /**
     * Conclui o pedido quitado (UC33, RN04).
     *
     * @param idPedido o número do pedido
     * @param idQuemFaz quem está logado ({@code UsuarioDTO.id()}), que fica no log de auditoria (RF18)
     * @throws RegraDeNegocioException se o pedido não existir, não estiver na etapa de conclusão ou
     *                                 tiver saldo devedor
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    void concluir(int idPedido, long idQuemFaz) throws RemoteException;

    /**
     * Conclui o pedido com saldo devedor, autorizado por um usuário Administrativo, com
     * justificativa (RN04, CT10). O servidor confere no banco o papel de quem autoriza e grava a
     * exceção no log de auditoria.
     *
     * @param idPedido       o número do pedido
     * @param idQuemAutoriza quem está logado ({@code UsuarioDTO.id()})
     * @param justificativa  o motivo da exceção
     * @throws RegraDeNegocioException se quem autoriza não for Administrativo nem Super Admin, se
     *                                 faltar a justificativa, se o pedido não existir, não estiver na
     *                                 etapa de conclusão ou não tiver saldo devedor
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    void concluirComExcecao(int idPedido, long idQuemAutoriza, String justificativa) throws RemoteException;

    /**
     * Cancela o pedido (RN08). Se ele já tinha entrado em produção, os insumos baixados viram perda.
     * O cancelamento vai para o log de auditoria com quem cancelou.
     *
     * @param idPedido o número do pedido
     * @param idQuemFaz quem está logado ({@code UsuarioDTO.id()}), que fica no log de auditoria (RF18)
     * @return o valor perdido em insumos; {@code 0.00} se o pedido não tinha entrado em produção
     * @throws RegraDeNegocioException se o pedido não existir ou já estiver concluído ou cancelado
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    BigDecimal cancelar(int idPedido, long idQuemFaz) throws RemoteException;
}

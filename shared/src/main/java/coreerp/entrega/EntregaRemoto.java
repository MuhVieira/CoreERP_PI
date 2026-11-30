package coreerp.entrega;

import coreerp.comum.RegraDeNegocioException;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.List;

/**
 * Contrato das entregas (RF08) para as estações, implementado no servidor.
 *
 * <p>A Cozinha registra por aqui a saída do pedido para entrega: o entregador, o custo do
 * deslocamento e a taxa cobrada do cliente. Na mesma chamada o pedido passa para "Em rota". Quando
 * uma regra impede a chamada, chega uma {@link RegraDeNegocioException} com a mensagem para mostrar
 * ao operador.</p>
 */
public interface EntregaRemoto extends Remote {

    /**
     * Registra a saída do pedido para entrega e passa o pedido para "Em rota". Se a entrega já tinha
     * sido combinada (sem a saída), ela é completada; o pedido continua com uma entrega só. A mudança
     * de status vai para o log de auditoria com quem fez (RF18).
     *
     * @param idQuemFaz quem está logado ({@code UsuarioDTO.id()})
     * @param saida     o pedido, o entregador, o custo e a taxa
     * @return a entrega gravada, com a data e hora da saída
     * @throws RegraDeNegocioException se quem faz não estiver cadastrado, se o pedido não existir, não
     *                                 for de entrega, não estiver pronto,
     *                                 já tiver saído, ou se faltar o entregador ou algum valor for
     *                                 negativo (a mensagem diz qual)
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    EntregaDTO registrarSaida(long idQuemFaz, SaidaParaEntregaDTO saida) throws RemoteException;

    /**
     * Busca a entrega de um pedido, para mostrar no detalhe ou preencher o diálogo da saída.
     *
     * @param idPedido o identificador do pedido
     * @return a entrega, ou {@code null} se o pedido ainda não tem entrega
     * @throws RemoteException se a estação não conseguir falar com o servidor (rede)
     */
    EntregaDTO buscarDoPedido(int idPedido) throws RemoteException;

    /**
     * Lista as entregas que saíram num período, da mais antiga para a mais recente.
     *
     * @param inicio o primeiro dia, inclusive
     * @param fim    o último dia, inclusive
     * @return as entregas do período, ou uma lista vazia
     * @throws RegraDeNegocioException se faltar uma das datas ou o início for depois do fim
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    List<EntregaDTO> listarDoPeriodo(LocalDate inicio, LocalDate fim) throws RemoteException;
}

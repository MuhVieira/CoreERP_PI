package coreerp.lgpd;

import coreerp.comum.RegraDeNegocioException;

import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * Contrato da anonimização de clientes pela LGPD (RNF03), implementado no servidor.
 *
 * <p>Numa operação só, troca os dados pessoais do cliente por valores anônimos e registra quem fez
 * na auditoria. Os pedidos continuam, para o faturamento e o estoque não mudarem.</p>
 */
public interface LgpdRemoto extends Remote {

    /** O começo do nome que fica no lugar do nome de um cliente anonimizado. */
    String NOME_ANONIMO = "Cliente anonimizado #";

    /**
     * Anonimiza um cliente. Não dá para desfazer. Só o Administrativo e o Super Admin anonimizam.
     *
     * @param idQuemFaz o usuário logado, que vai para a auditoria
     * @param idCliente o cliente
     * @return o que foi trocado
     * @throws RegraDeNegocioException se o cliente não existir, já estiver anonimizado ou o usuário não puder
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    ClienteAnonimizadoDTO anonimizarCliente(long idQuemFaz, int idCliente) throws RemoteException;
}

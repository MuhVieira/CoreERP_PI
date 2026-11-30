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

    /**
     * Anonimiza um cliente. Não dá para desfazer.
     *
     * @param idCliente     o cliente
     * @param idFuncionario quem pediu, para a auditoria
     * @return o que foi trocado
     * @throws RegraDeNegocioException se o cliente não existir ou já estiver anonimizado
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    ClienteAnonimizadoDTO anonimizarCliente(int idCliente, int idFuncionario) throws RemoteException;
}

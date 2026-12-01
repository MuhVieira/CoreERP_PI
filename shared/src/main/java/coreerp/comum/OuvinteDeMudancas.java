package coreerp.comum;

import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * Callback exportado por cada estação (porta {@link Rede#PORTA_ESTACAO}) para receber do servidor
 * o aviso de que algum dado mudou em outra estação.
 */
public interface OuvinteDeMudancas extends Remote {

    /**
     * Chamado pelo servidor quando alguma estação altera dados de uma área do sistema.
     *
     * @param tipo a área que mudou
     * @throws RemoteException se o servidor não conseguir falar com esta estação
     */
    void mudou(TipoMudanca tipo) throws RemoteException;
}

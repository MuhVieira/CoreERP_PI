package coreerp.comum;

import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * Contrato de inscrição de avisos de mudança, publicado pelo servidor na porta
 * {@link Rede#PORTA_SERVIDOR}. Cada estação se inscreve ao entrar e se desinscreve ao sair.
 */
public interface NotificacaoRemoto extends Remote {

    /**
     * Inscreve uma estação para receber avisos de mudança em tempo real.
     *
     * @param ouvinte o callback exportado pela estação
     * @throws RemoteException se a estação não conseguir falar com o servidor
     */
    void inscrever(OuvinteDeMudancas ouvinte) throws RemoteException;

    /**
     * Remove a inscrição da estação (ao sair ou fechar a janela).
     *
     * @param ouvinte o callback anteriormente inscrito
     * @throws RemoteException se a estação não conseguir falar com o servidor
     */
    void desinscrever(OuvinteDeMudancas ouvinte) throws RemoteException;
}

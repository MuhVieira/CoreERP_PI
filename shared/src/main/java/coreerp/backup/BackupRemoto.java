package coreerp.backup;

import coreerp.comum.RegraDeNegocioException;

import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * Contrato da cópia de segurança do banco (RNF05), implementado no servidor.
 *
 * <p>A cópia roda no servidor com o {@code pg_dump}, que lê a senha do {@code ~/.pgpass} do usuário
 * do sistema: a senha não passa pela rede nem fica na linha de comando.</p>
 */
public interface BackupRemoto extends Remote {

    /**
     * Faz uma cópia de segurança agora e apaga as mais antigas que passarem do limite.
     *
     * @return o arquivo gerado e as cópias apagadas
     * @throws RegraDeNegocioException se o {@code pg_dump} falhar (a mensagem diz o quê)
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    CopiaDeSegurancaDTO fazerCopiaAgora() throws RemoteException;
}

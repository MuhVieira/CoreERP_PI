package coreerp.backup;

import coreerp.comum.RegraDeNegocioException;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * Contrato da cópia de segurança do banco (RNF05), implementado no servidor.
 *
 * <p>A cópia roda no servidor com o {@code pg_dump}, que lê a senha do {@code ~/.pgpass} do usuário
 * do sistema: a senha não passa pela rede nem fica na linha de comando.</p>
 */
public interface BackupRemoto extends Remote {

    /**
     * Faz uma cópia de segurança agora e apaga as mais antigas que passarem do limite. Só o Super
     * Admin faz, e a cópia vai para a auditoria.
     *
     * @param idQuemFaz o usuário logado
     * @return o arquivo gerado e as cópias apagadas
     * @throws RegraDeNegocioException se o {@code pg_dump} falhar ou o usuário não for Super Admin
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    CopiaDeSegurancaDTO fazerCopiaAgora(long idQuemFaz) throws RemoteException;

    /**
     * As cópias guardadas no servidor, da mais recente para a mais antiga. Só o Super Admin vê.
     *
     * @param idQuemFaz o usuário logado
     * @return as cópias, ou uma lista vazia
     * @throws RegraDeNegocioException se o usuário não for Super Admin
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    List<CopiaDeSegurancaDTO> listarCopias(long idQuemFaz) throws RemoteException;
}

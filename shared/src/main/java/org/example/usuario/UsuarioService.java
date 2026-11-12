package org.example.usuario;

import org.example.comum.RegraDeNegocioException;

import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * Contrato do login (M01), usado pelas estações e implementado no Host.
 *
 * <p>Estende {@link Remote} porque vai ser chamado pela rede via RMI: a estação
 * chama {@link #entrar} como se o objeto estivesse ali, e o Java leva a chamada até o Host.</p>
 */
public interface UsuarioService extends Remote {

    /**
     * Confere o login e a senha e devolve quem entrou.
     *
     * @param login nome de usuário digitado
     * @param senha senha digitada
     * @return o usuário, com o papel dele, se o login e a senha estiverem certos
     * @throws RegraDeNegocioException se o login ou a senha estiverem errados,
     *                                 ou se o usuário estiver inativo
     * @throws RemoteException         se a estação não conseguir falar com o Host (rede)
     */
    UsuarioDTO entrar(String login, char[] senha) throws RegraDeNegocioException, RemoteException;
}

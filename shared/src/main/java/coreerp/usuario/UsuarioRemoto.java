package coreerp.usuario;

import coreerp.comum.RegraDeNegocioException;

import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * Contrato do login (M01, UC01), usado pelas estações e implementado no servidor.
 *
 * <p>Cadastrar usuários e trocar papéis fica num contrato à parte, o
 * {@link GestaoDeUsuariosRemoto}, porque é só do Super Admin.</p>
 *
 * <p>Estende {@link Remote} porque vai ser chamado pela rede via RMI: a estação
 * chama {@link #entrar} como se o objeto estivesse ali, e o Java leva a chamada até o servidor.</p>
 *
 * <p>Segue o padrão de nomes dos contratos de rede: {@code XxxRemoto} no {@code shared}
 * e {@code XxxRemotoImpl} no pacote {@code remoto} do módulo, no {@code server}.</p>
 */
public interface UsuarioRemoto extends Remote {

    /**
     * Confere o login e a senha e devolve quem entrou.
     *
     * @param login nome de usuário digitado
     * @param senha senha digitada
     * @return o usuário, com o papel dele, se o login e a senha estiverem certos
     * @throws RegraDeNegocioException se o login ou a senha estiverem errados,
     *                                 ou se o usuário estiver sem um papel de acesso válido
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    UsuarioDTO entrar(String login, char[] senha) throws RegraDeNegocioException, RemoteException;
}

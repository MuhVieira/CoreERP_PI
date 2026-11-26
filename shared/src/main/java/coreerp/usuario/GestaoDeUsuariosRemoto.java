package coreerp.usuario;

import coreerp.comum.RegraDeNegocioException;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * Contrato da gestão de usuários (M01), usado pela aba "Usuários e papéis" das Configurações.
 *
 * <p>Cobre o UC03 "Gerenciar usuários" e o UC04 "Atribuir papel ao usuário", que o RF17 liga na
 * matriz de rastreabilidade da ES2. Ficou separado do {@link UsuarioRemoto} porque o login serve
 * a qualquer pessoa, antes de entrar, e a gestão é só do Super Admin (RN01).</p>
 *
 * <p>Os métodos recebem o {@code idQuemPede}, o identificador de quem está logado na estação
 * ({@link UsuarioDTO#id()}). O servidor confere no banco se essa pessoa é mesmo Super Admin, em
 * vez de confiar no papel que a estação diz ter.</p>
 */
public interface GestaoDeUsuariosRemoto extends Remote {

    /**
     * Lista os usuários cadastrados, em ordem de nome.
     *
     * @param idQuemPede quem está logado
     * @return os usuários, sem senha
     * @throws RegraDeNegocioException se quem pede não for Super Admin
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    List<UsuarioCadastradoDTO> listarUsuarios(long idQuemPede) throws RemoteException;

    /**
     * Cadastra um usuário novo, já com o papel dele.
     *
     * @param idQuemPede quem está logado
     * @param novo       os dados do formulário
     * @return o usuário gravado, como aparece na lista
     * @throws RegraDeNegocioException se quem pede não for Super Admin ou se algum dado não
     *                                 for aceito (a mensagem diz qual)
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    UsuarioCadastradoDTO cadastrarUsuario(long idQuemPede, NovoUsuarioDTO novo) throws RemoteException;

    /**
     * Troca o papel de acesso de um usuário.
     *
     * @param idQuemPede quem está logado
     * @param idUsuario  o usuário que vai mudar de papel
     * @param papel      o papel novo
     * @throws RegraDeNegocioException se quem pede não for Super Admin, se o usuário não existir
     *                                 ou se ele for o último Super Admin
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    void atribuirPapel(long idQuemPede, long idUsuario, Papel papel) throws RemoteException;

    /**
     * Troca a senha de um usuário, por exemplo quando ele esqueceu a dele.
     *
     * @param idQuemPede quem está logado
     * @param idUsuario  o usuário que vai ter a senha trocada
     * @param novaSenha  a senha nova
     * @throws RegraDeNegocioException se quem pede não for Super Admin, se o usuário não existir
     *                                 ou se a senha for curta demais
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    void redefinirSenha(long idQuemPede, long idUsuario, char[] novaSenha) throws RemoteException;

    /**
     * Lista os setores, para o formulário de cadastro.
     *
     * @return os setores, em ordem de nome
     * @throws RemoteException se a estação não conseguir falar com o servidor (rede)
     */
    List<OpcaoDTO> listarSetores() throws RemoteException;

    /**
     * Lista os cargos, para o formulário de cadastro.
     *
     * @return os cargos, em ordem de nome
     * @throws RemoteException se a estação não conseguir falar com o servidor (rede)
     */
    List<OpcaoDTO> listarCargos() throws RemoteException;
}

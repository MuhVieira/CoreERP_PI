package coreerp.usuario;

import coreerp.comum.RegraDeNegocioException;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * Contrato da gestão de usuários e funcionários (M01 e RF20), usado pela aba "Usuários e papéis"
 * das Configurações e pela tela do RH.
 *
 * <p>Cobre o UC03 "Gerenciar usuários" e o UC04 "Atribuir papel ao usuário", que o RF17 liga na
 * matriz de rastreabilidade da ES2, e o cadastro de colaboradores do RF20 (dependentes, telefones e
 * edição dos dados). Ficou separado do {@link UsuarioRemoto} porque o login serve a qualquer
 * pessoa, antes de entrar, e a gestão é só do Super Admin (RN01).</p>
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
     * Lista os funcionários com todos os dados do RH, em ordem de nome (RF20).
     *
     * @param idQuemPede quem está logado
     * @return os funcionários, sem senha
     * @throws RegraDeNegocioException se quem pede não for Super Admin
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    List<FuncionarioDTO> listarFuncionarios(long idQuemPede) throws RemoteException;

    /**
     * Cadastra um funcionário novo, que já entra no sistema com o login, a senha inicial e o
     * papel escolhidos (UC03 e RF20).
     *
     * @param idQuemPede quem está logado
     * @param novo       os dados do formulário
     * @return o funcionário gravado
     * @throws RegraDeNegocioException se quem pede não for Super Admin ou se algum dado não
     *                                 for aceito (a mensagem diz qual)
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    FuncionarioDTO cadastrarFuncionario(long idQuemPede, NovoFuncionarioDTO novo) throws RemoteException;

    /**
     * Atualiza os dados pessoais e trabalhistas de um funcionário (RF20). O login, o papel e a
     * senha não mudam aqui.
     *
     * @param idQuemPede    quem está logado
     * @param idFuncionario o funcionário que vai ser alterado
     * @param dados         os dados novos
     * @return o funcionário com os dados novos
     * @throws RegraDeNegocioException se quem pede não for Super Admin, se o funcionário não
     *                                 existir ou se algum dado não for aceito (a mensagem diz qual)
     * @throws RemoteException         se a estação não conseguir falar com o servidor (rede)
     */
    FuncionarioDTO atualizarFuncionario(long idQuemPede, long idFuncionario, DadosDoFuncionarioDTO dados)
            throws RemoteException;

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

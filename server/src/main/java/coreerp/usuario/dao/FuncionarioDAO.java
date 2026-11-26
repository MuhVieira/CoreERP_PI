package coreerp.usuario.dao;

import coreerp.comum.RegraDeNegocioException;
import coreerp.usuario.Papel;
import coreerp.usuario.model.Cargo;
import coreerp.usuario.model.Funcionario;
import coreerp.usuario.model.LogAuditoria;
import coreerp.usuario.model.Setor;

import java.util.List;

/**
 * O que o M01 precisa ler e gravar sobre os funcionários, que são os usuários do sistema.
 *
 * <p>Tem duas implementações: {@link FuncionarioHibernateDAO}, que usa o PostgreSQL, e
 * {@link FuncionarioEmMemoriaDAO}, que usamos nos testes das regras do {@code UsuarioService}.</p>
 *
 * <p>As gravações recebem junto a linha do log de auditoria (UC05), e as duas coisas são gravadas
 * juntas: ou entram as duas, ou nenhuma. Assim não fica usuário criado sem registro de quem criou.</p>
 */
public interface FuncionarioDAO {

    /**
     * Procura um funcionário pelo identificador.
     *
     * @param idFuncionario o {@code id_funcionario}
     * @return o funcionário, ou {@code null} se não existir
     */
    Funcionario buscarPorId(int idFuncionario);

    /**
     * Procura um funcionário pelo login, sem diferenciar maiúsculas de minúsculas
     * ("Leonor" e "leonor" são o mesmo usuário).
     *
     * @param login o login digitado
     * @return o funcionário, ou {@code null} se ninguém usa esse login
     */
    Funcionario buscarPorLogin(String login);

    /**
     * Lista todos os funcionários, em ordem de nome.
     *
     * @return a lista, vazia se não houver nenhum
     */
    List<Funcionario> listarTodos();

    /**
     * Diz se o CPF já é de algum funcionário.
     *
     * @param cpf o CPF só com os dígitos
     * @return {@code true} se já existe
     */
    boolean cpfEmUso(String cpf);

    /**
     * Diz se o e-mail já é de algum funcionário, sem diferenciar maiúsculas de minúsculas.
     *
     * @param email o e-mail
     * @return {@code true} se já existe
     */
    boolean emailEmUso(String email);

    /**
     * Conta quantos funcionários têm um papel. Serve para não deixar o sistema sem Super Admin.
     *
     * @param papel o papel procurado
     * @return quantos funcionários têm esse papel
     */
    long contarPorPapel(Papel papel);

    /**
     * Grava um funcionário novo e a linha do log, juntos. O identificador gerado fica no objeto.
     *
     * @param novo     o funcionário, já conferido pelo service
     * @param registro a linha do log de auditoria
     * @throws RegraDeNegocioException se o banco recusar por login, CPF ou e-mail repetido
     */
    void cadastrar(Funcionario novo, LogAuditoria registro);

    /**
     * Grava as mudanças de um funcionário que já existe e a linha do log, juntos.
     *
     * @param funcionario o funcionário com os dados novos
     * @param registro    a linha do log de auditoria
     * @throws IllegalArgumentException se o funcionário não existir
     */
    void atualizar(Funcionario funcionario, LogAuditoria registro);

    /**
     * Lista os setores, em ordem de nome, para a tela escolher um.
     *
     * @return os setores cadastrados
     */
    List<Setor> listarSetores();

    /**
     * Lista os cargos, em ordem de nome, para a tela escolher um.
     *
     * @return os cargos cadastrados
     */
    List<Cargo> listarCargos();

    /**
     * Procura um setor pelo identificador.
     *
     * @param idSetor o {@code id_setor}
     * @return o setor, ou {@code null} se não existir
     */
    Setor buscarSetor(int idSetor);

    /**
     * Procura um cargo pelo identificador.
     *
     * @param idCargo o {@code id_cargo}
     * @return o cargo, ou {@code null} se não existir
     */
    Cargo buscarCargo(int idCargo);
}

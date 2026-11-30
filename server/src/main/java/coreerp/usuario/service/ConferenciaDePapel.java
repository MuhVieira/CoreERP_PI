package coreerp.usuario.service;

import coreerp.comum.RegraDeNegocioException;
import coreerp.usuario.Papel;
import coreerp.usuario.dao.FuncionarioDAO;
import coreerp.usuario.model.Funcionario;

/**
 * Confere no banco quem está pedindo uma ação pela rede (RN01). A estação já esconde o que o papel
 * não pode usar, mas o servidor confere de novo, porque o identificador vem da estação.
 */
public class ConferenciaDePapel {

    private final FuncionarioDAO funcionarios;

    /**
     * Cria a conferência sobre os funcionários do banco.
     *
     * @param funcionarios de onde vem o papel de cada usuário
     */
    public ConferenciaDePapel(FuncionarioDAO funcionarios) {
        this.funcionarios = funcionarios;
    }

    /**
     * Converte o identificador que veio pela rede: fora da faixa de {@code int} vira 0, que não
     * existe no banco.
     *
     * @param id o identificador recebido
     * @return o identificador como {@code int}
     */
    public static int paraId(long id) {
        return id < 0 || id > Integer.MAX_VALUE ? 0 : (int) id;
    }

    /**
     * Confere que o usuário existe, com qualquer papel.
     *
     * @param idQuemFaz o usuário logado
     * @return o funcionário do banco
     * @throws RegraDeNegocioException se o usuário não estiver cadastrado
     */
    public Funcionario usuario(long idQuemFaz) {
        Funcionario quem = funcionarios.buscarPorId(paraId(idQuemFaz));
        if (quem == null) {
            throw new RegraDeNegocioException("O seu usuário não foi encontrado no servidor. Entre de novo no sistema.");
        }
        return quem;
    }

    /**
     * Confere que o usuário é Administrativo ou Super Admin.
     *
     * @param idQuemFaz o usuário logado
     * @param oQue      o que ele quer fazer, para a mensagem (ex.: "cadastrar fornecedores")
     * @return o funcionário do banco
     * @throws RegraDeNegocioException se o usuário não existir ou for Operacional
     */
    public Funcionario gestao(long idQuemFaz, String oQue) {
        Funcionario quem = usuario(idQuemFaz);
        if (quem.getPapel() != Papel.ADMINISTRATIVO && quem.getPapel() != Papel.SUPER_ADMIN) {
            throw new RegraDeNegocioException("Só um usuário Administrativo pode " + oQue + ".");
        }
        return quem;
    }

    /**
     * Confere que o usuário é o Super Admin.
     *
     * @param idQuemFaz o usuário logado
     * @param oQue      o que ele quer fazer, para a mensagem (ex.: "fazer a cópia de segurança")
     * @return o funcionário do banco
     * @throws RegraDeNegocioException se o usuário não existir ou não for Super Admin
     */
    public Funcionario superAdmin(long idQuemFaz, String oQue) {
        Funcionario quem = usuario(idQuemFaz);
        if (quem.getPapel() != Papel.SUPER_ADMIN) {
            throw new RegraDeNegocioException("Só o Super Admin pode " + oQue + ".");
        }
        return quem;
    }
}

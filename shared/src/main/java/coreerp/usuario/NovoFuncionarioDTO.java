package coreerp.usuario;

import java.io.Serializable;

/**
 * O que a tela manda ao servidor para cadastrar um funcionário, que também é usuário do sistema
 * (UC03 e RF20). O banco não tem usuário sem funcionário nem funcionário sem login.
 *
 * <p>A senha vai como {@code char[]}, do mesmo jeito que no login, para a tela poder apagar a
 * senha da memória depois de enviar. Por ser um array, o {@code toString} do record não mostra o
 * conteúdo da senha.</p>
 *
 * @param dados os dados pessoais e trabalhistas
 * @param login nome usado para entrar, que não pode se repetir
 * @param senha senha inicial
 * @param papel papel de acesso da RN01
 */
public record NovoFuncionarioDTO(DadosDoFuncionarioDTO dados, String login, char[] senha, Papel papel)
        implements Serializable {
}

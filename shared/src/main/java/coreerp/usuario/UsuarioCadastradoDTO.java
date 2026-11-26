package coreerp.usuario;

import java.io.Serializable;

/**
 * Um usuário como aparece na lista da aba "Usuários e papéis" (UC03).
 *
 * <p>Igual ao {@link UsuarioDTO}, não leva a senha nem o hash dela: isso nunca sai do servidor
 * (RNF09). O setor e o cargo vêm só com o nome, que é o que a tela mostra.</p>
 *
 * @param id     identificador do usuário no banco ({@code id_funcionario})
 * @param nome   nome completo
 * @param login  nome usado para entrar, ex.: "leonor"
 * @param email  e-mail do funcionário
 * @param setor  nome do setor, ex.: "Atendimento"
 * @param cargo  nome do cargo, ex.: "Atendente"
 * @param papel  papel de acesso da RN01, ou {@code null} se o banco ainda tiver um papel antigo
 *               (ex.: PRODUCAO); nesse caso a pessoa não entra até o Super Admin atribuir um papel
 */
public record UsuarioCadastradoDTO(long id, String nome, String login, String email, String setor,
                                   String cargo, Papel papel) implements Serializable {
}

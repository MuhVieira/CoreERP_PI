package coreerp.usuario.remoto;

import coreerp.comum.RegraDeNegocioException;
import coreerp.usuario.Papel;
import coreerp.usuario.UsuarioDTO;
import coreerp.usuario.UsuarioRemoto;

import java.util.Arrays;
import java.util.List;

/**
 * <b>PROVISÓRIO.</b> Login com usuários fixos, publicado pelo servidor até o M01 ficar pronto.
 *
 * <p>Os usuários e senhas estão escritos aqui no código, o que <b>nunca</b> pode ir
 * para a versão final. Quando existir o {@code UsuarioRemotoImpl} (conferindo o hash da
 * senha na tabela {@code funcionario}), esta classe deve ser apagada e o
 * {@code AppServidor} passa a publicar a implementação nova.</p>
 *
 * <table>
 *   <caption>Usuários de teste</caption>
 *   <tr><th>Usuário</th><th>Senha</th><th>Papel</th></tr>
 *   <tr><td>lucas</td><td>1234</td><td>Administrativo</td></tr>
 *   <tr><td>leonor</td><td>1234</td><td>Operacional</td></tr>
 *   <tr><td>jose</td><td>1234</td><td>Operacional</td></tr>
 *   <tr><td>admin</td><td>admin</td><td>Super Admin</td></tr>
 * </table>
 */
public class UsuarioRemotoProvisorio implements UsuarioRemoto {

    private record UsuarioDeTeste(UsuarioDTO dados, String senha) {
    }

    private final List<UsuarioDeTeste> usuarios = List.of(
            new UsuarioDeTeste(new UsuarioDTO(1, "lucas", "Lucas", Papel.ADMINISTRATIVO), "1234"),
            new UsuarioDeTeste(new UsuarioDTO(2, "leonor", "Leonor", Papel.OPERACIONAL), "1234"),
            new UsuarioDeTeste(new UsuarioDTO(3, "jose", "José", Papel.OPERACIONAL), "1234"),
            new UsuarioDeTeste(new UsuarioDTO(4, "admin", "Administrador", Papel.SUPER_ADMIN), "admin")
    );

    @Override
    public UsuarioDTO entrar(String login, char[] senha) {
        for (UsuarioDeTeste u : usuarios) {
            if (u.dados().login().equalsIgnoreCase(login) && Arrays.equals(u.senha().toCharArray(), senha)) {
                return u.dados();
            }
        }
        throw new RegraDeNegocioException("Usuário ou senha inválidos. Confira e tente de novo.");
    }
}

package org.example.login;

import org.example.comum.RegraDeNegocioException;
import org.example.usuario.Papel;
import org.example.usuario.UsuarioDTO;
import org.example.usuario.UsuarioService;

import java.util.Arrays;
import java.util.List;

/**
 * <b>PROVISÓRIO.</b> Login de mentira, para testar as telas antes do Host ficar pronto.
 *
 * <p>Os usuários e senhas estão escritos aqui no código, o que <b>nunca</b> pode ir
 * para a versão final. Quando o {@code UsuarioService} de verdade estiver rodando no Host
 * (com a senha guardada como hash no banco), esta classe deve ser apagada e o
 * {@code ConexaoHost} passa a buscar o service pelo RMI.</p>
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
public class UsuarioServiceProvisorio implements UsuarioService {

    private record UsuarioDeTeste(UsuarioDTO dados, String senha) {
    }

    private final List<UsuarioDeTeste> usuarios = List.of(
            new UsuarioDeTeste(new UsuarioDTO(1, "lucas", "Lucas", Papel.ADMINISTRATIVO), "1234"),
            new UsuarioDeTeste(new UsuarioDTO(2, "leonor", "Leonor", Papel.OPERACIONAL), "1234"),
            new UsuarioDeTeste(new UsuarioDTO(3, "jose", "José", Papel.OPERACIONAL), "1234"),
            new UsuarioDeTeste(new UsuarioDTO(4, "admin", "Administrador", Papel.SUPER_ADMIN), "admin")
    );

    @Override
    public UsuarioDTO entrar(String login, char[] senha) throws RegraDeNegocioException {
        esperarUmPouco(); // imita o tempo da rede, para ver o "Entrando..." funcionando
        for (UsuarioDeTeste u : usuarios) {
            if (u.dados().login().equalsIgnoreCase(login) && Arrays.equals(u.senha().toCharArray(), senha)) {
                return u.dados();
            }
        }
        throw new RegraDeNegocioException("Usuário ou senha inválidos. Confira e tente de novo.");
    }

    private static void esperarUmPouco() {
        try {
            Thread.sleep(400);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

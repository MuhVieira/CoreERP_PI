package coreerp.principal;

import coreerp.usuario.Papel;
import coreerp.usuario.UsuarioDTO;

/**
 * Guarda quem está logado nesta estação enquanto o programa estiver aberto.
 *
 * <p>Qualquer tela pode consultar o usuário e o papel dele, por exemplo para esconder
 * um botão que só o Administrativo pode usar (RN04: exceção de saldo devedor).</p>
 *
 * <pre>{@code
 * if (Sessao.temPapel(Papel.ADMINISTRATIVO)) { ... }
 * }</pre>
 *
 * <p>O Super Admin passa em toda checagem de papel, mesmo que a tela não o cite: o grupo decidiu
 * que ele acessa todas as áreas do sistema, sem barreira em nenhum módulo (RN01: "acesso total").</p>
 */
public final class Sessao {

    private static UsuarioDTO usuario;

    private Sessao() {
    }

    /**
     * Registra o usuário que acabou de entrar.
     *
     * @param usuarioLogado o usuário devolvido pelo login
     */
    public static void iniciar(UsuarioDTO usuarioLogado) {
        usuario = usuarioLogado;
    }

    /** Apaga o usuário da sessão (botão "Sair"). */
    public static void encerrar() {
        usuario = null;
    }

    /**
     * Quem está logado.
     *
     * @return o usuário, ou {@code null} se ninguém entrou
     */
    public static UsuarioDTO usuario() {
        return usuario;
    }

    /**
     * O identificador de quem está logado, que o servidor grava no log de auditoria.
     *
     * @return o identificador, ou {@code 0} se ninguém entrou (o servidor recusa)
     */
    public static long idDoUsuario() {
        return usuario == null ? 0 : usuario.id();
    }

    /**
     * Confere se o usuário logado tem algum dos papéis.
     *
     * @param papeis os papéis aceitos
     * @return {@code true} se houver alguém logado com um desses papéis, ou se ele for Super Admin
     */
    public static boolean temPapel(Papel... papeis) {
        if (usuario == null) {
            return false;
        }
        if (usuario.papel() == Papel.SUPER_ADMIN) {
            return true;
        }
        for (Papel p : papeis) {
            if (usuario.papel() == p) {
                return true;
            }
        }
        return false;
    }
}

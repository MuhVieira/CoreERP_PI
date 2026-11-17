package org.example.principal;

import org.example.usuario.Papel;
import org.example.usuario.UsuarioDTO;

/**
 * Guarda quem está logado nesta estação enquanto o programa estiver aberto.
 *
 * <p>Qualquer tela pode consultar o usuário e o papel dele, por exemplo para esconder
 * um botão que só o Administrativo pode usar (RN04: exceção de saldo devedor).</p>
 *
 * <pre>{@code
 * if (Sessao.temPapel(Papel.ADMINISTRATIVO, Papel.SUPER_ADMIN)) { ... }
 * }</pre>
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
     * Confere se o usuário logado tem algum dos papéis.
     *
     * @param papeis os papéis aceitos
     * @return {@code true} se houver alguém logado com um desses papéis
     */
    public static boolean temPapel(Papel... papeis) {
        if (usuario == null) {
            return false;
        }
        for (Papel p : papeis) {
            if (usuario.papel() == p) {
                return true;
            }
        }
        return false;
    }
}

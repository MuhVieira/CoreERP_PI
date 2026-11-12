package org.example.principal;

import org.example.login.UsuarioServiceProvisorio;
import org.example.usuario.UsuarioService;

/**
 * Único lugar da estação que sabe de onde vêm os services do Host.
 *
 * <p><b>Hoje:</b> devolve um service provisório, que roda aqui mesmo na estação,
 * para as telas poderem ser feitas antes do Host ficar pronto.</p>
 *
 * <p><b>Próxima etapa (RMI):</b> trocar o corpo dos métodos por uma busca no
 * registro RMI do Host. As telas não mudam nada, porque só conhecem a interface:</p>
 *
 * <pre>{@code
 * Registry registro = LocateRegistry.getRegistry(IP_DO_HOST, 1099);
 * return (UsuarioService) registro.lookup("UsuarioService");
 * }</pre>
 */
public final class ConexaoHost {

    private static UsuarioService usuarioService;

    private ConexaoHost() {
    }

    /**
     * O service de login (M01).
     *
     * @return o service que confere usuário e senha
     */
    public static synchronized UsuarioService usuarios() {
        if (usuarioService == null) {
            usuarioService = new UsuarioServiceProvisorio();
        }
        return usuarioService;
    }
}

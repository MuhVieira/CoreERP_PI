package coreerp.usuario.remoto;

import coreerp.comum.RegraDeNegocioException;
import coreerp.usuario.Papel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UsuarioRemotoProvisorioTest {

    private final UsuarioRemotoProvisorio usuarios = new UsuarioRemotoProvisorio();

    @Test
    void loginIgnoraMaiusculas() {
        assertEquals(Papel.SUPER_ADMIN, usuarios.entrar("ADMIN", "admin".toCharArray()).papel());
    }

    @Test
    void senhaErradaLancaRegraDeNegocio() {
        assertThrows(RegraDeNegocioException.class, () -> usuarios.entrar("lucas", "errada".toCharArray()));
    }

    @Test
    void usuarioInexistenteLancaRegraDeNegocio() {
        assertThrows(RegraDeNegocioException.class, () -> usuarios.entrar("ninguem", "1234".toCharArray()));
    }
}

package coreerp.usuario.remoto;

import coreerp.comum.RegraDeNegocioException;
import coreerp.usuario.Papel;
import coreerp.usuario.UsuarioDTO;
import coreerp.usuario.service.CenarioDeUsuarios;
import org.junit.jupiter.api.Test;

import static coreerp.usuario.service.CenarioDeUsuarios.SENHA_DO_LUCAS;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UsuarioRemotoImplTest {

    private final CenarioDeUsuarios cenario = new CenarioDeUsuarios();
    private final UsuarioRemotoImpl login = new UsuarioRemotoImpl(cenario.service);

    @Test
    void devolveQuemEntrouComOPapel() {
        UsuarioDTO usuario = login.entrar("Lucas", SENHA_DO_LUCAS.toCharArray());

        assertEquals(cenario.lucas.getIdFuncionario(), usuario.id());
        assertEquals("lucas", usuario.login());
        assertEquals("Lucas", usuario.nome());
        assertEquals(Papel.SUPER_ADMIN, usuario.papel());
    }

    @Test
    void apagaACopiaDaSenhaMesmoQuandoErra() {
        char[] certa = SENHA_DO_LUCAS.toCharArray();
        char[] errada = "errada".toCharArray();

        login.entrar("lucas", certa);
        assertThrows(RegraDeNegocioException.class, () -> login.entrar("lucas", errada));

        assertArrayEquals(new char[certa.length], certa);
        assertArrayEquals(new char[errada.length], errada);
    }
}

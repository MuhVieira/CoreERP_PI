package coreerp.principal;

import coreerp.usuario.Papel;
import coreerp.usuario.UsuarioDTO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessaoTest {

    @AfterEach
    void sair() {
        Sessao.encerrar();
    }

    @Test
    void semNinguemLogadoNaoTemPapelNenhum() {
        assertNull(Sessao.usuario());
        assertFalse(Sessao.temPapel(Papel.OPERACIONAL, Papel.ADMINISTRATIVO, Papel.SUPER_ADMIN));
    }

    @Test
    void operacionalSoPassaNoProprioPapel() {
        Sessao.iniciar(new UsuarioDTO(2, "leonor", "Leonor", Papel.OPERACIONAL));

        assertTrue(Sessao.temPapel(Papel.OPERACIONAL));
        assertFalse(Sessao.temPapel(Papel.ADMINISTRATIVO));
        assertFalse(Sessao.temPapel(Papel.SUPER_ADMIN));
    }

    @Test
    void administrativoNaoPassaNoQueESoDoSuperAdmin() {
        Sessao.iniciar(new UsuarioDTO(5, "patricia", "Patrícia", Papel.ADMINISTRATIVO));

        assertTrue(Sessao.temPapel(Papel.ADMINISTRATIVO));
        assertFalse(Sessao.temPapel(Papel.SUPER_ADMIN));
    }

    @Test
    void superAdminPassaEmTodaChecagem() {
        Sessao.iniciar(new UsuarioDTO(1, "lucas", "Lucas", Papel.SUPER_ADMIN));

        assertTrue(Sessao.temPapel(Papel.OPERACIONAL));
        assertTrue(Sessao.temPapel(Papel.ADMINISTRATIVO));
        assertTrue(Sessao.temPapel());
    }
}

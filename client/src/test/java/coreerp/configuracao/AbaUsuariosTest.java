package coreerp.configuracao;

import coreerp.usuario.Papel;
import coreerp.visual.SeloStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AbaUsuariosTest {

    @Test
    void seloMostraONomeDoPapelEAvisaQuandoNaoTem() {
        assertEquals("Super Admin", AbaUsuarios.seloDoPapel(Papel.SUPER_ADMIN).texto());
        assertEquals(SeloStatus.Tom.ROXO, AbaUsuarios.seloDoPapel(Papel.SUPER_ADMIN).tom());
        assertEquals(SeloStatus.Tom.AZUL, AbaUsuarios.seloDoPapel(Papel.ADMINISTRATIVO).tom());
        assertEquals("Sem papel válido", AbaUsuarios.seloDoPapel(null).texto());
        assertEquals(SeloStatus.Tom.AMBAR, AbaUsuarios.seloDoPapel(null).tom());
    }
}

package coreerp.configuracao;

import coreerp.usuario.Papel;
import coreerp.visual.SeloStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AbaUsuariosTest {

    @Test
    void seloMostraONomeDoPapelEAvisaQuandoNaoTem() {
        assertEquals("Super Admin", AbaUsuarios.seloDoPapel(Papel.SUPER_ADMIN).texto());
        assertEquals(SeloStatus.Tom.ROXO, AbaUsuarios.seloDoPapel(Papel.SUPER_ADMIN).tom());
        assertEquals(SeloStatus.Tom.AZUL, AbaUsuarios.seloDoPapel(Papel.ADMINISTRATIVO).tom());
        assertEquals("Sem papel válido", AbaUsuarios.seloDoPapel(null).texto());
        assertEquals(SeloStatus.Tom.AMBAR, AbaUsuarios.seloDoPapel(null).tom());
    }

    @Test
    void leADataNoFormatoDaLoja() {
        assertEquals(LocalDate.of(1998, 8, 15), AbaUsuarios.lerData(" 15/08/1998 "));
        assertNull(AbaUsuarios.lerData("1998-08-15"));
        assertNull(AbaUsuarios.lerData("31/02/2026"));
        assertNull(AbaUsuarios.lerData(null));
    }
}

package coreerp.principal;

import coreerp.usuario.Papel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModuloTest {

    @Test
    void soOSuperAdminVeORh() {
        assertTrue(Modulo.RH.visivelPara(Papel.SUPER_ADMIN));
        assertFalse(Modulo.RH.visivelPara(Papel.ADMINISTRATIVO));
        assertFalse(Modulo.RH.visivelPara(Papel.OPERACIONAL));
    }

    @Test
    void oOperacionalSoVeOsPaineisDoDiaADia() {
        assertTrue(Modulo.PEDIDOS.visivelPara(Papel.OPERACIONAL));
        assertTrue(Modulo.COZINHA.visivelPara(Papel.OPERACIONAL));
        assertFalse(Modulo.CONFIGURACOES.visivelPara(Papel.OPERACIONAL));
        assertTrue(Modulo.CONFIGURACOES.visivelPara(Papel.ADMINISTRATIVO));
    }
}

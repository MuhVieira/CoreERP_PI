package coreerp.usuario.model;

import coreerp.usuario.Papel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PapelDoBancoTest {

    private final PapelDoBanco conversor = new PapelDoBanco();

    @Test
    void gravaONomeDoPapel() {
        assertEquals("SUPER_ADMIN", conversor.convertToDatabaseColumn(Papel.SUPER_ADMIN));
        assertNull(conversor.convertToDatabaseColumn(null));
    }

    @Test
    void leOsTresPapeisDaRn01() {
        assertEquals(Papel.OPERACIONAL, conversor.convertToEntityAttribute("OPERACIONAL"));
        assertEquals(Papel.ADMINISTRATIVO, conversor.convertToEntityAttribute("ADMINISTRATIVO"));
        assertEquals(Papel.SUPER_ADMIN, conversor.convertToEntityAttribute("SUPER_ADMIN"));
    }

    @Test
    void papelAntigoDoBancoViraSemPapel() {
        for (String antigo : new String[]{"PRODUCAO", "ATENDIMENTO", "ENTREGA", "GERENTE", "ESTOQUE", "ADMIN"}) {
            assertNull(conversor.convertToEntityAttribute(antigo), antigo);
        }
        assertNull(conversor.convertToEntityAttribute(null));
    }
}

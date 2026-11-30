package coreerp.comum;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentosTest {

    @Test
    void cpfValidoPeloDigitoVerificador() {
        assertTrue(Documentos.cpfValido("123.456.789-09"));
        assertTrue(Documentos.cpfValido("111.444.777-35"));
        assertTrue(Documentos.cpfValido("34567891228"));
        assertFalse(Documentos.cpfValido("123.456.789-10"));
        assertFalse(Documentos.cpfValido("123.456.789-00"));
        assertFalse(Documentos.cpfValido("111.111.111-11"));
        assertFalse(Documentos.cpfValido("1234567890"));
        assertFalse(Documentos.cpfValido("123456789091"));
        assertFalse(Documentos.cpfValido(null));
    }
}

package coreerp.comum;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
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

    @Test
    void cnpjValidoPeloDigitoVerificador() {
        assertTrue(Documentos.cnpjValido("11.222.333/0001-81"));
        assertTrue(Documentos.cnpjValido("11444777000161"));
        assertFalse(Documentos.cnpjValido("11.222.333/0001-80"));
        assertFalse(Documentos.cnpjValido("11.222.333/0001-91"));
        assertFalse(Documentos.cnpjValido("00.000.000/0000-00"));
        assertFalse(Documentos.cnpjValido("1122233300018"));
        assertFalse(Documentos.cnpjValido(null));
    }

    @Test
    void documentoDoClienteEhCpfOuCnpjComOsVerificadoresCertos() {
        assertNull(Documentos.problemaNoCpfOuCnpj("321.654.987-91"));
        assertNull(Documentos.problemaNoCpfOuCnpj("11.222.333/0001-81"));
        assertEquals("O CPF 321.654.987-90 não é válido: confira os dígitos.",
                Documentos.problemaNoCpfOuCnpj("321.654.987-90"));
        assertEquals("O CNPJ 11222333000180 não é válido: confira os dígitos.",
                Documentos.problemaNoCpfOuCnpj(" 11222333000180 "));
        assertEquals("Informe um CPF (11 dígitos) ou um CNPJ (14 dígitos).", Documentos.problemaNoCpfOuCnpj("321.654.987"));
        assertEquals("Informe um CPF (11 dígitos) ou um CNPJ (14 dígitos).", Documentos.problemaNoCpfOuCnpj(null));
    }

    @Test
    void telefoneFormatadoComDddETraco() {
        assertEquals("(19) 98111-0003", Documentos.telefoneFormatado("19981110003"));
        assertEquals("(19) 3887-0001", Documentos.telefoneFormatado("(19)38870001"));
        assertEquals("123", Documentos.telefoneFormatado(" 123 "));
        assertEquals("", Documentos.telefoneFormatado(null));
    }

    @Test
    void celularTemOnzeDigitosEFixoDez() {
        assertEquals(11, Documentos.maximoDoTelefone("199"));
        assertEquals(10, Documentos.maximoDoTelefone("193"));
        assertEquals(0, Documentos.maximoDoTelefone("197"));
        assertEquals(0, Documentos.maximoDoTelefone("19"));
    }

    @Test
    void comecoDeTelefoneRecusaODigitoQueNaoCabe() {
        assertTrue(Documentos.comecoDeTelefone(""));
        assertTrue(Documentos.comecoDeTelefone("1"));
        assertTrue(Documentos.comecoDeTelefone("19981110003"));
        assertTrue(Documentos.comecoDeTelefone("1938870001"));
        assertFalse(Documentos.comecoDeTelefone("0"));
        assertFalse(Documentos.comecoDeTelefone("10"));
        assertFalse(Documentos.comecoDeTelefone("191"));
        assertFalse(Documentos.comecoDeTelefone("198"));
        assertFalse(Documentos.comecoDeTelefone("199811100031"));
        assertFalse(Documentos.comecoDeTelefone("19388700011"));
    }

    @Test
    void problemaNoTelefoneDizOQueFalta() {
        assertNull(Documentos.problemaNoTelefone("(19) 98111-0003"));
        assertNull(Documentos.problemaNoTelefone("(19) 3887-0001"));
        assertTrue(Documentos.problemaNoTelefone("98111-0003").contains("está sem o DDD"));
        assertTrue(Documentos.problemaNoTelefone("3887-0001").contains("está sem o DDD"));
        assertTrue(Documentos.problemaNoTelefone("(01) 98111-0003").contains("DDD errado"));
        assertTrue(Documentos.problemaNoTelefone("(19) 78111-0003").contains("não existe"));
        assertEquals("O celular (19) 9811-1000 precisa ter 11 dígitos com o DDD, por exemplo (19) 98111-0003.",
                Documentos.problemaNoTelefone("(19) 9811-1000"));
        assertEquals("O telefone fixo (19) 38870-0011 precisa ter 10 dígitos com o DDD, por exemplo (19) 3887-0001.",
                Documentos.problemaNoTelefone("(19) 38870-0011"));
        assertTrue(Documentos.problemaNoTelefone("19").contains("incompleto"));
        assertTrue(Documentos.problemaNoTelefone(" ").startsWith("Digite o telefone"));
    }
}

package coreerp.usuario.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HashDeSenhaTest {

    private static final String SHA256_DE_ABC = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";

    private final HashDeSenha hash = new HashDeSenha(1_000);

    @Test
    void geraNoFormatoPbkdf2SemASenhaNoTexto() {
        String gerado = hash.gerar("bolo-de-pote".toCharArray());

        assertTrue(gerado.startsWith("pbkdf2_sha256$1000$"));
        assertFalse(gerado.contains("bolo-de-pote"));
        assertTrue(gerado.length() <= 255, "precisa caber em senha_hash VARCHAR(255)");
    }

    @Test
    void confereASenhaCertaERecusaAErrada() {
        String gerado = hash.gerar("bolo-de-pote".toCharArray());

        assertTrue(hash.confere("bolo-de-pote".toCharArray(), gerado));
        assertFalse(hash.confere("bolo-de-Pote".toCharArray(), gerado));
    }

    @Test
    void mesmaSenhaGeraHashesDiferentesPorCausaDoSal() {
        assertNotEquals(hash.gerar("12345678".toCharArray()), hash.gerar("12345678".toCharArray()));
    }

    @Test
    void usaAsRepeticoesGuardadasNoHash() {
        String deOutraVersao = new HashDeSenha(2_000).gerar("brigadeiro".toCharArray());

        assertTrue(hash.confere("brigadeiro".toCharArray(), deOutraVersao));
    }

    @Test
    void aceitaOSha256DoBancoEntregue() {
        assertTrue(hash.confere("abc".toCharArray(), SHA256_DE_ABC));
        assertTrue(hash.confere("abc".toCharArray(), SHA256_DE_ABC.toUpperCase()));
        assertFalse(hash.confere("abd".toCharArray(), SHA256_DE_ABC));
    }

    @Test
    void recusaFormatoDesconhecidoESenhaVazia() {
        assertFalse(hash.confere("hash".toCharArray(), "hash"));
        assertFalse(hash.confere("x".toCharArray(), "pbkdf2_sha256$abc$sal$hash"));
        assertFalse(hash.confere("x".toCharArray(), null));
        assertFalse(hash.confere(new char[0], hash.gerar("x".toCharArray())));
        assertFalse(hash.confere(null, SHA256_DE_ABC));
    }

    @Test
    void naoMexeNoArrayDaSenha() {
        char[] senha = "torta-de-morango".toCharArray();
        String gerado = hash.gerar(senha);
        hash.confere(senha, gerado);

        assertArrayEquals("torta-de-morango".toCharArray(), senha);
    }

    @Test
    void repeticoesPrecisamSerPositivas() {
        assertThrows(IllegalArgumentException.class, () -> new HashDeSenha(0));
    }
}

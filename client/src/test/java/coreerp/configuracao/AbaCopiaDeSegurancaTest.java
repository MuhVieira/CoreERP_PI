package coreerp.configuracao;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AbaCopiaDeSegurancaTest {

    @Test
    void tamanhoEmBytesKbMbEGb() {
        assertEquals("—", AbaCopiaDeSeguranca.tamanho(-1));
        assertEquals("512 bytes", AbaCopiaDeSeguranca.tamanho(512));
        assertEquals("2,0 KB", AbaCopiaDeSeguranca.tamanho(2048));
        assertEquals("2,4 MB", AbaCopiaDeSeguranca.tamanho(2_516_582));
        assertEquals("1,0 GB", AbaCopiaDeSeguranca.tamanho(1L << 30));
    }
}

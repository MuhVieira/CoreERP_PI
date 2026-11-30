package coreerp.configuracao;

import coreerp.parametro.DadosDaLojaDTO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class AbaLojaTest {

    @Test
    void formularioCertoViraOsDadosComOsDocumentosSoComDigitos() {
        AbaLoja.Leitura leitura = AbaLoja.ler(" Sabor & Magia ", "11.222.333/0001-81", "(19) 98000-1234",
                " Rua das Flores, 120 ", "Simples Nacional", "4,5", "60", "8");

        assertNull(leitura.erro());
        assertEquals(new DadosDaLojaDTO("Sabor & Magia", "11222333000181", "19980001234", "Rua das Flores, 120",
                "Simples Nacional", new BigDecimal("4.5"), new BigDecimal("60"), 8), leitura.dados());
    }

    @Test
    void formularioComProblemaDizOQueCorrigir() {
        assertEquals("Preencha o nome da loja.", AbaLoja.ler(" ", "", "", "", "", "6", "55", "10").erro());
        assertEquals("O CNPJ da loja não é válido: confira os dígitos.",
                AbaLoja.ler("Loja", "12.345.678/0001-00", "", "", "", "6", "55", "10").erro());
        assertEquals("Digite o imposto estimado, de 0 a 100 (por exemplo 6).",
                AbaLoja.ler("Loja", "", "", "", "", "120", "55", "10").erro());
        assertEquals("Digite a capacidade da cozinha em encomendas por dia (0 é sem limite).",
                AbaLoja.ler("Loja", "", "", "", "", "6", "55", "").erro());
        assertNull(AbaLoja.ler("Loja", "", "", "", "", "6", "55", "0").erro());
    }

    @Test
    void cnpjAparecePontuado() {
        assertEquals("11.222.333/0001-81", AbaLoja.cnpjFormatado("11222333000181"));
        assertEquals("", AbaLoja.cnpjFormatado(""));
    }
}

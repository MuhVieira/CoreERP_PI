package coreerp.cozinha;

import coreerp.entrega.SaidaParaEntregaDTO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DialogoSaidaParaEntregaTest {

    @Test
    void leOsValoresNoJeitoBrasileiroEVazioValeZero() {
        DialogoSaidaParaEntrega.Leitura leitura = DialogoSaidaParaEntrega.ler(8, " Diego ", "1.009,5", "");

        assertNull(leitura.erro());
        assertEquals(new SaidaParaEntregaDTO(8, "Diego", new BigDecimal("1009.50"), new BigDecimal("0.00")), leitura.saida());
    }

    @Test
    void avisaOQueCorrigir() {
        assertEquals("Informe quem vai levar o pedido.", DialogoSaidaParaEntrega.ler(8, " ", "9", "14").erro());
        assertEquals("Digite o custo do deslocamento em reais, ex.: 9,00 (ou deixe vazio).",
                DialogoSaidaParaEntrega.ler(8, "Diego", "abc", "14").erro());
        assertEquals("Digite a taxa cobrada do cliente em reais, ex.: 14,00 (ou deixe vazio).",
                DialogoSaidaParaEntrega.ler(8, "Diego", "9", "-1").erro());
    }
}

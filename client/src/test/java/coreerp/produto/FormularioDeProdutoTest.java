package coreerp.produto;

import coreerp.insumo.InsumoDTO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FormularioDeProdutoTest {

    private static final InsumoDTO FARINHA = insumo(1, "Farinha de trigo", "g", "0.0065");
    private static final InsumoDTO OVO = insumo(2, "Ovo", "un", "0.8500");

    private static InsumoDTO insumo(int id, String nome, String unidade, String custo) {
        return new InsumoDTO(id, nome, unidade, BigDecimal.TEN, BigDecimal.ONE, new BigDecimal(custo), null,
                BigDecimal.ZERO, 0, null);
    }

    @Test
    void formularioCertoViraOProdutoComAFicha() {
        List<FormularioDeProduto.Linha> linhas = List.of(new FormularioDeProduto.Linha(FARINHA, new BigDecimal("300")),
                new FormularioDeProduto.Linha(OVO, new BigDecimal("2")));

        FormularioDeProduto.Leitura leitura = FormularioDeProduto.ler(" Bolo de pote ", "14", linhas);

        assertNull(leitura.erro());
        assertEquals(new NovoProdutoDTO("Bolo de pote", new BigDecimal("14.00"), List.of(
                new ItemDaReceitaDTO(1, new BigDecimal("300")), new ItemDaReceitaDTO(2, new BigDecimal("2")))),
                leitura.produto());
        assertEquals(new BigDecimal("3.65"), FormularioDeProduto.custo(linhas));
    }

    @Test
    void semNomeOuPrecoDizOQueCorrigir() {
        assertEquals("Preencha o nome do produto.", FormularioDeProduto.ler(" ", "14,00", List.of()).erro());
        assertEquals("Digite o preço de venda, maior que zero (ex.: 14,00).",
                FormularioDeProduto.ler("Bolo", "0,00", List.of()).erro());
        assertNull(FormularioDeProduto.ler("Bolo", "1.250,00", List.of()).erro());
    }
}

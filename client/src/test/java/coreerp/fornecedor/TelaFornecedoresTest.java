package coreerp.fornecedor;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TelaFornecedoresTest {

    private static final FornecedorDTO LATICINIOS = new FornecedorDTO(2, "Laticínios Vale Verde", "55666777000181",
            null, List.of("1938870002"), List.of("Creme de leite", "Leite integral"), new BigDecimal("77.00"), null);

    @Test
    void documentoComPontuacao() {
        assertEquals("CNPJ 55.666.777/0001-81", TelaFornecedores.documentoFormatado("55666777000181"));
        assertEquals("CPF 529.982.247-25", TelaFornecedores.documentoFormatado("52998224725"));
    }

    @Test
    void buscaPorNomeDocumentoEInsumo() {
        assertTrue(TelaFornecedores.passaNaBusca(LATICINIOS, "vale"));
        assertTrue(TelaFornecedores.passaNaBusca(LATICINIOS, "55.666"));
        assertTrue(TelaFornecedores.passaNaBusca(LATICINIOS, "creme"));
        assertFalse(TelaFornecedores.passaNaBusca(LATICINIOS, "ovos"));
    }

    @Test
    void ultimaCompraEmPalavras() {
        LocalDate hoje = LocalDate.of(2026, 11, 30);

        assertEquals("—", TelaFornecedores.ultimaCompra(null, hoje));
        assertEquals("hoje", TelaFornecedores.ultimaCompra(LocalDateTime.of(2026, 11, 30, 8, 0), hoje));
        assertEquals("há 10 dias", TelaFornecedores.ultimaCompra(LocalDateTime.of(2026, 11, 20, 8, 0), hoje));
        assertEquals("02/08/2026", TelaFornecedores.ultimaCompra(LocalDateTime.of(2026, 8, 2, 8, 0), hoje));
    }

    @Test
    void formularioConfereAntesDeMandar() {
        assertEquals("Preencha o nome do fornecedor.", TelaFornecedores.ler(" ", "", "", "").erro());
        assertEquals("O e-mail \"vendas@\" não é válido.",
                TelaFornecedores.ler("Granja", "11.222.333/0001-81", "vendas@", "").erro());
        TelaFornecedores.Leitura certo = TelaFornecedores.ler("Granja", "11.222.333/0001-81", "",
                "(19) 3887-0002, (19) 98111-0003");
        assertNull(certo.erro());
        assertEquals(List.of("(19) 3887-0002", "(19) 98111-0003"), certo.novo().telefones());
    }
}
